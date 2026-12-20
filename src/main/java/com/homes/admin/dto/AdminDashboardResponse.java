package com.homes.admin.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminDashboardResponse {

    private long totalUsers;
    private long activeUsers;
    private long inactiveUsers;

    private long totalProperties;
    private long publishedProperties;
    private long draftProperties;
    private long suspendedProperties;
    private long archivedProperties;
    private long rentedProperties;
    private long soldProperties;

    private long pendingEnquiries;
    private long pendingViewingRequests;
    private long openReports;
}