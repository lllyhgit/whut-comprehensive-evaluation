package edu.whut.eval.domain.application.repository;

import edu.whut.eval.domain.application.model.ApplicationSubmission;

import java.util.Optional;

/**
 * 申请提交聚合仓储。
 */
public interface ApplicationSubmissionRepository {

    /**
     * 按申请主键读取申请聚合。
     */
    Optional<ApplicationSubmission> findById(Long applicationId);

    /**
     * 保存申请聚合及其附件。
     */
    ApplicationSubmission save(ApplicationSubmission applicationSubmission);

    /**
     * 仅更新申请状态和版本（审核动作），不触碰附件绑定。
     * C 组专用：符合 application_submission 的 RW 权限边界。
     */
    ApplicationSubmission saveStatusOnly(ApplicationSubmission applicationSubmission);
}
