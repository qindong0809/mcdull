package io.gitee.dqcer.mcdull.system.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文件预览与解压中心配置。
 */
@ConfigurationProperties(prefix = "mcdull.file-center")
public class FileCenterProperties {

    private Preview preview = new Preview();
    private Unzip unzip = new Unzip();
    private Convert convert = new Convert();

    public Preview getPreview() {
        return preview;
    }

    public void setPreview(Preview preview) {
        this.preview = preview;
    }

    public Unzip getUnzip() {
        return unzip;
    }

    public void setUnzip(Unzip unzip) {
        this.unzip = unzip;
    }

    public Convert getConvert() {
        return convert;
    }

    public void setConvert(Convert convert) {
        this.convert = convert;
    }

    public static class Preview {
        private boolean enabled = true;
        private int tokenTtlSeconds = 300;
        private long maxInlineSizeMb = 200;
        private String tokenSecret = "mcdull-file-preview-dev-secret-change-me";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getTokenTtlSeconds() {
            return tokenTtlSeconds;
        }

        public void setTokenTtlSeconds(int tokenTtlSeconds) {
            this.tokenTtlSeconds = tokenTtlSeconds;
        }

        public long getMaxInlineSizeMb() {
            return maxInlineSizeMb;
        }

        public void setMaxInlineSizeMb(long maxInlineSizeMb) {
            this.maxInlineSizeMb = maxInlineSizeMb;
        }

        public String getTokenSecret() {
            return tokenSecret;
        }

        public void setTokenSecret(String tokenSecret) {
            this.tokenSecret = tokenSecret;
        }
    }

    public static class Unzip {
        private boolean enabled = true;
        private long maxSourceSizeMb = 500;
        private long maxTotalUncompressedMb = 2048;
        private int maxEntries = 10000;
        private long maxSingleEntryMb = 100;
        private int maxDepth = 20;
        private int compressionRatioThreshold = 200;
        private int taskTtlHours = 24;
        private int maxConcurrentTasks = 2;
        private String tempDir = "./tmp/unzip";
        private int tokenTtlSeconds = 300;
        private long maxPreviewEntryMb = 20;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public long getMaxSourceSizeMb() {
            return maxSourceSizeMb;
        }

        public void setMaxSourceSizeMb(long maxSourceSizeMb) {
            this.maxSourceSizeMb = maxSourceSizeMb;
        }

        public long getMaxTotalUncompressedMb() {
            return maxTotalUncompressedMb;
        }

        public void setMaxTotalUncompressedMb(long maxTotalUncompressedMb) {
            this.maxTotalUncompressedMb = maxTotalUncompressedMb;
        }

        public int getMaxEntries() {
            return maxEntries;
        }

        public void setMaxEntries(int maxEntries) {
            this.maxEntries = maxEntries;
        }

        public long getMaxSingleEntryMb() {
            return maxSingleEntryMb;
        }

        public void setMaxSingleEntryMb(long maxSingleEntryMb) {
            this.maxSingleEntryMb = maxSingleEntryMb;
        }

        public int getMaxDepth() {
            return maxDepth;
        }

        public void setMaxDepth(int maxDepth) {
            this.maxDepth = maxDepth;
        }

        public int getCompressionRatioThreshold() {
            return compressionRatioThreshold;
        }

        public void setCompressionRatioThreshold(int compressionRatioThreshold) {
            this.compressionRatioThreshold = compressionRatioThreshold;
        }

        public int getTaskTtlHours() {
            return taskTtlHours;
        }

        public void setTaskTtlHours(int taskTtlHours) {
            this.taskTtlHours = taskTtlHours;
        }

        public int getMaxConcurrentTasks() {
            return maxConcurrentTasks;
        }

        public void setMaxConcurrentTasks(int maxConcurrentTasks) {
            this.maxConcurrentTasks = maxConcurrentTasks;
        }

        public String getTempDir() {
            return tempDir;
        }

        public void setTempDir(String tempDir) {
            this.tempDir = tempDir;
        }

        public int getTokenTtlSeconds() {
            return tokenTtlSeconds;
        }

        public void setTokenTtlSeconds(int tokenTtlSeconds) {
            this.tokenTtlSeconds = tokenTtlSeconds;
        }

        public long getMaxPreviewEntryMb() {
            return maxPreviewEntryMb;
        }

        public void setMaxPreviewEntryMb(long maxPreviewEntryMb) {
            this.maxPreviewEntryMb = maxPreviewEntryMb;
        }
    }

    public static class Convert {
        private boolean enabled = false;
        private String engine = "LIBREOFFICE";
        private int timeoutSeconds = 120;
        private long maxSizeMb = 100;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getEngine() {
            return engine;
        }

        public void setEngine(String engine) {
            this.engine = engine;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        public long getMaxSizeMb() {
            return maxSizeMb;
        }

        public void setMaxSizeMb(long maxSizeMb) {
            this.maxSizeMb = maxSizeMb;
        }
    }
}
