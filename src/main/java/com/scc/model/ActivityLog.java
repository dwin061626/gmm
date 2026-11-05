package com.scc.model;

public record ActivityLog(int logId, int uId, String actionType, String description, String timestamp) {
}