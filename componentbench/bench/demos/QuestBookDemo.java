package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.Quest;
import dev.dryaides.minuit.widget.QuestBookComponent;

import java.util.List;

/** A quest book: status tabs, search, folded categories with levels, the tracked quest, the chosen quest's page. */
public final class QuestBookDemo implements Demo {
    private static final Currency EMERALDS = Currency.of("Emeralds", ItemView.of("minecraft:emerald"));

    private static List<Quest> quests() {
        Quest smith = new Quest("Iron for the smith").category("Village").tag("Lv 5").giver("Armorer")
                .lore("The forge went cold when the mine flooded. Bring iron and it will burn again.")
                .step("Find the ore").goal("Talk to the armorer", 1, 1).goal("Mine iron ore", 12, 12)
                .step("Forge the blade").goal("Smelt iron ingots", 5, 12).hint("A blast furnace smelts twice as fast")
                .goal("Forge an iron sword", 0, 1)
                .reward(EMERALDS, 8).reward(ItemView.of("minecraft:iron_sword")).reward(ItemView.of("minecraft:bread", 6));
        return List.of(
                new Quest("Light the beacon").category("Main story").tag("Lv 8").status(Quest.Status.DONE),
                new Quest("Find the stronghold").category("Main story").tag("Lv 14").giver("Cartographer")
                        .goal("Throw eyes of ender", 3, 12).hint("Follow where they fly")
                        .reward(ItemView.of("minecraft:ender_eye", 4)),
                smith,
                new Quest("Cure the zombie villager").category("Village").tag("Lv 5")
                        .goal("Throw a splash potion of weakness", 0, 1).goal("Feed a golden apple", 0, 1),
                new Quest("Protect the iron farm").category("Village").tag("Lv 6").status(Quest.Status.FAILED));
    }

    private static QuestBookComponent book(Box box) {
        List<Quest> quests = quests();
        QuestBookComponent book = new QuestBookComponent(box, quests).onTrack(q -> { });
        book.tracked(quests.get(1));
        book.show(quests.get(2));
        return book;
    }

    @Override
    public void states(Stage stage) {
        stage.state("smith's quest open, stronghold tracked", 320, 190, s -> s.add(book(new Box("book", 6, 6, 308, 178))));
        stage.state("long page scrolls", 320, 130, s -> {
            Quest raid = new Quest("Raid the bastion").category("Nether").tag("Lv 32").giver("Piglin brute")
                    .lore("Gold piles high behind the bridges. Wear gold, bring fire resistance, and leave before the brutes wake.")
                    .goal("Brew fire resistance", 3, 3).goal("Cross the lava bridge", 1, 1)
                    .goal("Loot the treasure room", 2, 4).hint("Chests sit under the gold blocks")
                    .goal("Break the gold blocks", 18, 40).goal("Defeat piglin brutes", 1, 5).goal("Return to the portal", 0, 1)
                    .reward(EMERALDS, 30).reward(ItemView.of("minecraft:netherite_scrap", 2))
                    .reward(ItemView.of("minecraft:golden_apple", 3));
            QuestBookComponent book = s.add(new QuestBookComponent(new Box("book", 6, 6, 308, 118), List.of(raid)));
            book.show(raid);
            // Wheel down over the page until its end shows: the reward strip under the last goal.
            s.scroll(260, 80, -20);
        });
        stage.state("Done tab clicked", 320, 190, s -> {
            QuestBookComponent book = s.add(book(new Box("book", 6, 6, 308, 178)));
            // The middle of the three status tabs, at the top of the left pane.
            s.click(book.box().x() + 70, book.box().y() + 2 + QuestBookComponent.BAR_H / 2);
        });
    }
}
