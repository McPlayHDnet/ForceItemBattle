package forceitembattle.commands;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import forceitembattle.commands.player.CommandInfoWiki;
import forceitembattle.model.ForceItemPlayer;
import forceitembattle.model.GameState;
import forceitembattle.model.RoundPhase;
import forceitembattle.model.Roster;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Same regression as {@code /info}: the link pointed at the held item instead of the force item. */
class CommandInfoWikiTest {

    private ServerMock server;
    private RoundPhase roundPhase;
    private Roster roster;
    private CommandInfoWiki command;

    @BeforeEach
    void setUp() {
        this.server = MockBukkit.mock();
        this.roundPhase = new RoundPhase();
        this.roster = new Roster();

        this.command = new CommandInfoWiki(this.roster, this.roundPhase);
        ((CustomCommand) this.command).setContext(
                new CommandContext(this.roundPhase, null, this.roster));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock playerHunting(Material forceItem, Material inHand, boolean spectating) {
        PlayerMock player = this.server.addPlayer("Understudy1");
        player.getInventory().setItemInMainHand(new ItemStack(inHand));

        ForceItemPlayer entry = new ForceItemPlayer(player, forceItem, 0, 0);
        entry.setSpectator(spectating);
        this.roster.add(player.getUniqueId(), entry);
        return player;
    }

    /** The URL lives in a click event that {@code nextMessage()} drops, so the message is serialised back to MiniMessage. */
    private void assertLinkedTo(PlayerMock player, String slug) {
        String rendered = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                .serialize(player.nextComponentMessage());

        assertTrue(rendered.contains("https://minecraft.wiki/" + slug),
                "expected a link to " + slug + " but the message was: " + rendered);
    }

    @Nested
    class DuringARound {

        @BeforeEach
        void roundIsRunning() {
            roundPhase.moveTo(GameState.MID_GAME);
        }

        @Test
        void linksToTheForceItem() {
            PlayerMock player = playerHunting(Material.DIAMOND, Material.STONE, false);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertLinkedTo(player, "Diamond");
        }

        @Test
        void anEmptyHandIsStillFine() {
            PlayerMock player = playerHunting(Material.DIAMOND, Material.AIR, false);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertLinkedTo(player, "Diamond");
        }

        @Test
        void aSpectatorIsRefused() {
            PlayerMock player = playerHunting(Material.DIAMOND, Material.STONE, true);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertTrue(player.nextMessage().contains("not playing"));
            assertNull(player.nextMessage(), "nothing follows the refusal");
        }

        @Test
        void aMidRoundJoinerIsRefused() {
            PlayerMock player = server.addPlayer("Latecomer");
            player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));

            command.onCommand(player, null, "infowiki", new String[0]);

            assertTrue(player.nextMessage().contains("not playing"));
            assertNull(player.nextMessage(), "nothing follows the refusal");
        }

        /** The wiki title-cases all but short joining words, so the slug is built: see {@code CustomMaterials.wikiSlugOf}. */
        @Test
        void theSlugFollowsTheWikiTitleRules() {
            PlayerMock player = playerHunting(Material.HEART_OF_THE_SEA, Material.STONE, false);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertLinkedTo(player, "Heart_of_the_Sea");
        }
    }

    @Nested
    class OutsideARound {

        @Test
        void linksToWhatIsHeld() {
            PlayerMock player = playerHunting(Material.DIAMOND, Material.STONE, false);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertLinkedTo(player, "Stone");
        }

        @Test
        void anEmptyHandIsRefused() {
            PlayerMock player = playerHunting(Material.DIAMOND, Material.AIR, false);

            command.onCommand(player, null, "infowiki", new String[0]);

            assertTrue(player.nextMessage().contains("need to hold an item"));
        }
    }
}
