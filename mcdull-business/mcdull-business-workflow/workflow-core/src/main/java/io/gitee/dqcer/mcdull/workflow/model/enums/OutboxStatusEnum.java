package io.gitee.dqcer.mcdull.workflow.model.enums;

import java.util.List;

/**
 * 发件箱事件状态机：事件状态的唯一权威定义。
 *
 * <p>流转：{@code PENDING → PROCESSING → SENT | DEAD}；领取租约超时由回收任务把 PROCESSING 复位为 PENDING。
 * DEAD 是死信终态，不再参与领取，需人工介入。原 FAILED 状态已废弃——它既被当作终态又出现在领取条件中，
 * 导致"失败待重试"与"永久失败"语义混淆。失败但未达上限写回 PENDING，达到上限写 DEAD，二者含义互斥。</p>
 *
 * <p>所有 SQL 中的状态值必须由本枚举派生后作为参数传入，Mapper XML 禁止硬编码状态字面量，
 * 防止状态语义在多个 SQL 片段间漂移。</p>
 *
 * @author dqcer
 */
public enum OutboxStatusEnum {

    /** 待投递：首次投递或退避重试到期。 */
    PENDING("PENDING", "待投递"),
    /** 投递中：已被领取并绑定租约。 */
    PROCESSING("PROCESSING", "投递中"),
    /** 终态：下游已确认送达。 */
    SENT("SENT", "已送达"),
    /** 终态：达到重试上限，死信隔离，不再自动投递。 */
    DEAD("DEAD", "死信-人工介入");

    private final String code;
    private final String text;

    OutboxStatusEnum(String code, String text) {
        this.code = code;
        this.text = text;
    }

    public String getCode() {
        return code;
    }

    public String getText() {
        return text;
    }

    /**
     * 可被 relay 领取的状态集合。领取 SQL 的条件只能由本方法派生，
     * 新增/删除可领取状态时不会遗漏 SQL 修改。
     */
    public static List<String> claimableCodes() {
        return List.of(PENDING.code);
    }

    /** 领取中状态，作为结算 SQL 的前置条件与租约凭证校验的一部分。 */
    public static String processingCode() {
        return PROCESSING.code;
    }

    /** 投递成功终态。 */
    public static String sentCode() {
        return SENT.code;
    }

    /** 等待下次重试的状态，与可领取状态一致。 */
    public static String retryWaitingCode() {
        return PENDING.code;
    }

    /** 达到重试上限后的死信终态。 */
    public static String terminalFailureCode() {
        return DEAD.code;
    }
}
