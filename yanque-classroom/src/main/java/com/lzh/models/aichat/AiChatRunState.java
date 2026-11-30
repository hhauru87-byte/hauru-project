package com.lzh.models.aichat;

/**
 * 一次问答运行的状态机。
 *
 * <p>只有正在生成可以进入终态；成功、失败和已停止都是不可逆终态，
 * 这样迟到的模型回调就不能覆盖学生已经看到的最终状态。</p>
 */
public enum AiChatRunState {
    PROCESSING,
    SUCCEEDED,
    FAILED,
    STOPPED;

    /** 判断当前状态能否合法转换到目标状态。 */
    public boolean canTransitionTo(AiChatRunState target) {
        return this == PROCESSING
                && (target == SUCCEEDED || target == FAILED || target == STOPPED);
    }

    /** 在执行状态写入前校验转换规则，数据库条件更新再提供最终的并发保护。 */
    public void requireTransitionTo(AiChatRunState target) {
        if (!canTransitionTo(target)) {
            throw new IllegalStateException("非法的问答运行状态转换：" + this + " -> " + target);
        }
    }
}
