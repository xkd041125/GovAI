package com.govai.exception;

import com.govai.common.ErrorCode;

public class AiServiceException extends BusinessException {

    public AiServiceException(String detailMessage) {
        super(ErrorCode.AI_SERVICE_ERROR, detailMessage);
    }
}
