package com.huong.callbackservice.exception;

import java.util.List;

public record ApiError(String code, String message, List<FieldIssue> errors) {
    public record FieldIssue(String field, String message){}
}
