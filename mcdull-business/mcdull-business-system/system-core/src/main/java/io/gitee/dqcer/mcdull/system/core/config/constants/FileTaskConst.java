package io.gitee.dqcer.mcdull.system.core.config.constants;

/**
 * 文件任务类型、状态与阶段常量。
 */
public final class FileTaskConst {

    private FileTaskConst() {
    }

    public static final class Type {
        public static final int UNZIP = 1;

        private Type() {
        }
    }

    public static final class Status {
        public static final int QUEUED = 0;
        public static final int RUNNING = 1;
        public static final int SUCCESS = 2;
        public static final int PARTIAL = 3;
        public static final int FAILED = 4;
        public static final int CANCELLED = 5;

        private Status() {
        }
    }

    public static final class Stage {
        public static final String QUEUED = "QUEUED";
        public static final String PRECHECK = "PRECHECK";
        public static final String EXTRACTING = "EXTRACTING";
        public static final String UPLOADING = "UPLOADING";
        public static final String FINISHING = "FINISHING";

        private Stage() {
        }
    }
}
