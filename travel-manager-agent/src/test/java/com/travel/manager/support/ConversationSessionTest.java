package com.travel.manager.support;

import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationSessionTest {
    @Test
    void clampsWindowAndReturnsDefensiveCopy() {
        ConversationSession session = new ConversationSession(2);
        for (int i = 0; i < 6; i++) session.addUserMessage("s", msg("m" + i));

        List<Msg> history = session.getHistory("s");
        assertThat(history).extracting(Msg::getTextContent).containsExactly("m2", "m3", "m4", "m5");
        history.clear();
        assertThat(session.getHistory("s")).hasSize(4);
    }

    @Test
    void replaceKeepsOnlyRecentWindow() {
        ConversationSession session = new ConversationSession(4);
        session.replace("s", List.of(msg("1"), msg("2"), msg("3"), msg("4"), msg("5")));
        assertThat(session.getHistory("s")).extracting(Msg::getTextContent).containsExactly("2", "3", "4", "5");
    }

    @Test
    void concurrentAddsRemainBoundedAndSafe() throws Exception {
        ConversationSession session = new ConversationSession(20);
        int count = 100;
        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int value = i;
            tasks.add(() -> { try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                session.addUserMessage("s", msg(Integer.toString(value))); });
        }
        tasks.forEach(executor::submit);
        start.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        assertThat(session.getHistory("s")).hasSize(20).doesNotContainNull();
    }

    private static Msg msg(String text) { return Msg.builder().role(MsgRole.USER).textContent(text).build(); }
}
