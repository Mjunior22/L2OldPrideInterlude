package events.promocode;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.network.serverpackets.NpcHtmlMessage;

public class PromoService
{
    private static final int CODES_PER_PAGE = 10;

    private static final PromoService INSTANCE = new PromoService();

    public static PromoService getInstance()
    {
        return INSTANCE;
    }

    public void showActiveCodes(Player player, int page)
    {
        final List<String> entries = new ArrayList<>();

        final String sql = "SELECT c.code, c.expire_at, "
            + "EXISTS(SELECT 1 FROM promo_code_usage u WHERE u.code=c.code AND (u.account_name=? OR u.hwid=?)) AS used "
            + "FROM promo_codes c WHERE c.active=1 "
            + "AND (c.expire_at IS NULL OR c.expire_at > NOW()) "
            + "AND (c.max_uses <= 0 OR c.used_count < c.max_uses) "
            + "AND EXISTS(SELECT 1 FROM promo_rewards r WHERE r.code=c.code) "
            + "ORDER BY c.code";

        try (Connection con = L2DatabaseFactory.getInstance().getConnection();
            PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, player.getAccountName());
            ps.setString(2, player.getHWID());

            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    final String code = rs.getString("code");
                    final Timestamp expire = rs.getTimestamp("expire_at");

                    final String date = expire == null ? "No limit" : new SimpleDateFormat("dd/MM/yyyy").format(expire);
                    final String status = rs.getBoolean("used") ? "<font color=\"808080\">Used</font>" : "<a action=\"bypass -h promo_redeem_ " + code + "\">Redeem</a>";

                    final StringBuilder sb = new StringBuilder();
                    sb.append("<table width=280 bgcolor=000000><tr>");
                    sb.append("<td width=130><font color=\"LEVEL\">").append(code).append("</font></td>");
                    sb.append("<td width=90 align=center>").append(date).append("</td>");
                    sb.append("<td width=60 align=right>").append(status).append("</td>");
                    sb.append("</tr></table>");

                    entries.add(sb.toString());
                }
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            player.sendMessage("Error loading codes.");
            return;
        }

        final int pages = Math.max(1, (entries.size() + CODES_PER_PAGE - 1) / CODES_PER_PAGE);
        page = Math.max(1, Math.min(page, pages));

        final StringBuilder sb = new StringBuilder("<html><title>Promo Codes</title><body><center>Active codes<br>");

        if (entries.isEmpty())
            sb.append("There are no active codes right now.<br>");

        for (int i = (page - 1) * CODES_PER_PAGE; i < Math.min(page * CODES_PER_PAGE, entries.size()); i++)
            sb.append(entries.get(i));

        if (pages > 1)
        {
            sb.append("<table width=280><tr><td width=100 align=left>");
            if (page > 1)
                sb.append("<a action=\"bypass -h promo_list ").append(page - 1).append("\">&lt; Previous</a>");
            sb.append("</td><td width=80 align=center>").append(page).append("/").append(pages).append("</td><td width=100 align=right>");
            if (page < pages)
                sb.append("<a action=\"bypass -h promo_list ").append(page + 1).append("\">Next &gt;</a>");
            sb.append("</td></tr></table>");
        }

        sb.append("<br><a action=\"bypass -h promo_back\">Back</a></center></body></html>");

        final NpcHtmlMessage html = new NpcHtmlMessage(0);
        html.setHtml(sb.toString());
        player.sendPacket(html);
    }

    @SuppressWarnings("resource")
	public void redeem(Player player, String code)
    {
        String hwid = player.getHWID();

        if (hwid == null || hwid.isEmpty())
        {
            player.sendMessage("Error validating HWID.");
            return;
        }

        String account = player.getAccountName();
        String charName = player.getName();
        String ip = player.getClient().getConnection().getInetAddress().getHostAddress();

        try (Connection con = L2DatabaseFactory.getInstance().getConnection())
        {
            con.setAutoCommit(false);

            // 1. Código
            PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM promo_codes WHERE code=? AND active=1 FOR UPDATE");
            ps.setString(1, code);

            ResultSet rs = ps.executeQuery();

            if (!rs.next())
            {
                player.sendMessage("Invalid or inactive code.");
                return;
            }

            // validade
            Timestamp expire = rs.getTimestamp("expire_at");

            if (expire != null && expire.before(new Timestamp(System.currentTimeMillis())))
            {
                player.sendMessage("Code has expired.");
                return;
            }

            // limite global
            int maxUses = rs.getInt("max_uses");
            int used = rs.getInt("used_count");

            if (maxUses > 0 && used >= maxUses)
            {
                player.sendMessage("Code expired.");
                return;
            }

            // HWID
            PreparedStatement checkHwid = con.prepareStatement(
                "SELECT 1 FROM promo_code_usage WHERE code=? AND hwid=?");
            checkHwid.setString(1, code);
            checkHwid.setString(2, hwid);

            if (checkHwid.executeQuery().next())
            {
                player.sendMessage("You've already used this code.");
                return;
            }

            // ACCOUNT
            PreparedStatement checkAccount = con.prepareStatement(
                "SELECT 1 FROM promo_code_usage WHERE code=? AND account_name=?");
            checkAccount.setString(1, code);
            checkAccount.setString(2, account);

            if (checkAccount.executeQuery().next())
            {
                player.sendMessage("You've already used this code.");
                return;
            }

            // recompensas
            PreparedStatement rewardPs = con.prepareStatement(
                "SELECT item_id, count FROM promo_rewards WHERE code=?");
            rewardPs.setString(1, code);

            ResultSet rewards = rewardPs.executeQuery();

            boolean hasReward = false;

            while (rewards.next())
            {
                hasReward = true;

                player.addItem("PromoCode",
                    rewards.getInt("item_id"),
                    rewards.getInt("count"),
                    player,
                    true);
            }

            if (!hasReward)
            {
                player.sendMessage("Code with no reward.");
                return;
            }

            // log uso
            PreparedStatement insert = con.prepareStatement(
                "INSERT INTO promo_code_usage (code, hwid, account_name, char_name, ip, used_at) VALUES (?, ?, ?, ?, ?, NOW())");

            insert.setString(1, code);
            insert.setString(2, hwid);
            insert.setString(3, account);
            insert.setString(4, charName);
            insert.setString(5, ip);
            insert.execute();

            // contador
            PreparedStatement update = con.prepareStatement(
                "UPDATE promo_codes SET used_count = used_count + 1 WHERE code=?");

            update.setString(1, code);
            update.execute();

            con.commit();

            player.sendMessage("Code successfully redeemed!");
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}