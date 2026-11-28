package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The quest book's tabs and search, and the step a quest opens on, on a small village quest line. */
class QuestBookTest {

    private static final Quest BEACON = new Quest("Light the beacon").category("Main story").status(Quest.Status.DONE);
    private static final Quest STRONGHOLD = new Quest("Find the stronghold").category("Main story");
    private static final Quest SMITH = new Quest("Iron for the smith").category("Village");
    private static final Quest FARM = new Quest("Protect the iron farm").category("Village").status(Quest.Status.FAILED);
    private static final Quest CURE = new Quest("Cure the zombie villager").category("Village");
    private static final Quest FISH = new Quest("Catch a pufferfish");
    private static final List<Quest> ALL = List.of(BEACON, STRONGHOLD, SMITH, FARM, CURE, FISH);

    @Test
    void searchFindsTitlesInTheTabOnlyAndACategoryNameListsItsQuests() {
        // "iron" is in two titles, but the farm quest failed: the Active tab keeps only the smith's.
        assertEquals(Map.of("Village", List.of(SMITH)), QuestBookComponent.listed(ALL, Quest.Status.ACTIVE, " IRON "));
        // "village" names a category and is also inside "Cure the zombie villager": the whole group shows once.
        assertEquals(Map.of("Village", List.of(SMITH, CURE)), QuestBookComponent.listed(ALL, Quest.Status.ACTIVE, "village"));
        // No search: groups in the order they first appear, the quest with no category under the empty key.
        assertEquals(List.of("Main story", "Village", ""),
                List.copyOf(QuestBookComponent.listed(ALL, Quest.Status.ACTIVE, "").keySet()));
    }

    @Test
    void aQuestOpensOnTheFirstStepWithAGoalLeft() {
        Quest smith = new Quest("Iron for the smith")
                .step("Find the ore").goal("Talk to the armorer", 1, 1).goal("Mine iron ore", 12, 12)
                .step("Forge the blade").goal("Smelt iron ingots", 5, 12).hint("Use the blast furnace")
                .step("Bring it back").goal("Give the sword", 0, 1);
        // Step one's goals are both reached: the player is on step two.
        assertEquals(1, smith.currentStep());
        // A failed goal is never done, so its step stays the current one even with its count reached.
        smith.steps().get(0).goals().get(1).failed(true);
        assertEquals(0, smith.currentStep());
    }
}
