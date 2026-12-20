package com.gather.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.gather.app.data.Event;
import com.gather.app.data.Task;
import com.gather.app.util.Rules;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Unit tests: pure calculations, executed on the computer without a phone. */
public class RulesTest {
    @Test
    public void passwordRuleIsTheSameAsTheServer() {
        assertTrue(Rules.strongPassword("Gather2026"));
        assertTrue(Rules.strongPassword("éééééé12"));
        assertFalse("too short", Rules.strongPassword("abc123"));
        assertFalse("no digit", Rules.strongPassword("abcdefgh"));
        assertFalse("no letter", Rules.strongPassword("12345678"));
        assertFalse("bcrypt limit: 72 bytes", Rules.strongPassword("a1" + "é".repeat(36)));
    }

    @Test
    public void email() {
        assertTrue(Rules.validEmail("feriel@demo.gather.app"));
        assertFalse(Rules.validEmail("feriel@demo"));
        assertFalse(Rules.validEmail("feriel demo@x.tn"));
        assertFalse(Rules.validEmail(""));
    }

    @Test
    public void percentNeverDividesByZero() {
        assertEquals(0, Rules.percent(0, 0));
        assertEquals(67, Rules.percent(2, 3));
        assertEquals(100, Rules.percent(5, 5));
    }

    @Test
    public void initials() {
        assertEquals("FB", Rules.initials("Feriel Bououazizi"));
        assertEquals("É", Rules.initials(" élan "));
        assertEquals("", Rules.initials(""));
    }

    @Test
    public void searchIgnoresCaseAndAccents() {
        assertTrue(Rules.contains("EVENEMENT", null, "Grand événement"));
        assertFalse(Rules.contains("robot", "Grand événement"));
    }

    @Test
    public void serverAddressIsCompleted() {
        assertEquals("http://10.0.2.2/gather/api/", Rules.normalizeUrl(" 10.0.2.2/gather/api "));
        assertEquals("https://x.tn/", Rules.normalizeUrl("https://x.tn/"));
    }

    @Test
    public void eventReadinessAndSeats() {
        Event e = new Event();
        e.tasksTotal = 5;
        e.tasksDone = 2;
        assertEquals(40, e.readiness());
        assertFalse("no limit = never full", e.isFull());
        e.capacity = 3L;
        e.registered = 3;
        assertTrue(e.isFull());
        e.endsAt = 100;
        assertFalse(e.isOver(99));
        assertTrue(e.isOver(101));
        e.status = "cancelled";
        assertTrue(e.isOver(99));
    }

    @Test
    public void aFinishedTaskIsNeverLate() {
        Task t = new Task();
        assertFalse("no deadline", t.isLate(1000));
        t.dueAt = 500L;
        assertTrue(t.isLate(1000));
        t.status = "done";
        assertFalse(t.isLate(1000));
    }

    @Test
    public void everyTaskIsExactlyOneOfCurrentLateDone() {
        Task noDeadline = new Task(), future = new Task(), late = new Task(), done = new Task(), doneLate = new Task();
        future.dueAt = 2000L;
        late.dueAt = 500L;
        done.status = doneLate.status = "done";
        doneLate.dueAt = 500L;
        for (Task t : new Task[]{noDeadline, future, late, done, doneLate}) {
            int groups = (t.isCurrent(1000) ? 1 : 0) + (t.isLate(1000) ? 1 : 0) + (t.isDone() ? 1 : 0);
            assertEquals(1, groups);
        }
        assertTrue(noDeadline.isCurrent(1000) && future.isCurrent(1000));
        assertTrue(late.isLate(1000));
        future.status = "doing";
        assertTrue("a task in progress is current", future.isCurrent(1000));
    }

    private static Event event(String title, long start, long end) {
        Event e = new Event();
        e.title = title;
        e.startsAt = start;
        e.endsAt = end;
        return e;
    }

    @Test
    public void upcomingMeansNotStartedAndPastMeansEnded() {
        Event before = event("a", 2000, 3000), during = event("b", 500, 3000), after = event("c", 100, 200);
        assertTrue(before.isUpcoming(1000) && !before.isPast(1000));
        assertFalse("in progress: only under All", during.isUpcoming(1000) || during.isPast(1000));
        assertTrue(after.isPast(1000) && !after.isUpcoming(1000));
        before.status = "cancelled";
        assertFalse(before.isUpcoming(1000) || before.isPast(1000));
        during.status = "completed";
        assertTrue(during.isPast(1000));
    }

    @Test
    public void agendaShowsTheNextEventFirstAndTheOldestLast() {
        List<Event> list = new ArrayList<>(Arrays.asList(event("old", 100, 200), event("later", 5000, 6000),
                event("recent", 700, 800), event("next", 2000, 3000)));
        list.sort(Event.agenda(1000));
        assertEquals("[next, later, recent, old]", list.toString());
    }

    @Test
    public void shortNames() {
        assertEquals("ISG Tunis", Rules.shortName("Institut Supérieur de Gestion de Tunis (ISG Tunis)"));
        assertEquals("Another school", Rules.shortName("Another school"));
        assertEquals("", Rules.shortName(""));
        assertEquals(null, Rules.shortName(null));
        assertEquals("IE", Rules.mark("IEEE ISG Student Branch"));
        assertEquals("3Z", Rules.mark("3ZERO ISG"));
        assertEquals("DC", Rules.mark("Debate Circle"));
        assertEquals("A", Rules.mark("A"));
    }
}
