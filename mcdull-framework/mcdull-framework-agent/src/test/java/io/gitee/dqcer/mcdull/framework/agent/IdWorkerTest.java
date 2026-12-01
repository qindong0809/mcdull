package io.gitee.dqcer.mcdull.framework.agent;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class IdWorkerTest {

    @Test
    void generatedIdsAreUniqueAndPositive() {
        IdWorker worker = new IdWorker(1, 1, 1);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long id = worker.nextId();
            assertTrue(id > 0, "雪花 ID 必须为正数");
            assertTrue(ids.add(id), "同一 Worker 内 ID 不得重复");
        }
        assertTrue(ids.size() == 1000, "应生成 1000 个不同的 ID");
    }

}
