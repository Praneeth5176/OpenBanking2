package com.openbanking.platform.util;

public final class CommonStatus {

    private CommonStatus() {
    }

    public enum RecordStatus {
        ACTIVE,
        INACTIVE,
        PENDING,
        SUCCESS,
        FAILED
    }

    public enum ApprovalStatus {
        DRAFT,
        PENDING,
        APPROVED,
        REJECTED
    }
}
