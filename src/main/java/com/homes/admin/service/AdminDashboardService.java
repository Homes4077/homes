package com.homes.admin.service;

import com.homes.admin.dto.AdminDashboardResponse;
import com.homes.property.model.PropertyStatus;
import com.homes.property.repository.PropertyRepository;
import com.homes.user.repository.UserRepository;
import com.homes.engagement.repository.EngagementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final EngagementRepository engagementRepository;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {

        long activeUsers = userRepository.countUsersByStatus(true);
        long inactiveUsers = userRepository.countUsersByStatus(false);

        long published = propertyRepository.countPropertiesByStatus(
                PropertyStatus.PUBLISHED
        );

        long drafts = propertyRepository.countPropertiesByStatus(
                PropertyStatus.DRAFT
        );

        long suspended = propertyRepository.countPropertiesByStatus(
                PropertyStatus.SUSPENDED
        );

        long archived = propertyRepository.countPropertiesByStatus(
                PropertyStatus.ARCHIVED
        );

        long rented = propertyRepository.countPropertiesByStatus(
                PropertyStatus.RENTED
        );

        long sold = propertyRepository.countPropertiesByStatus(
                PropertyStatus.SOLD
        );

        return AdminDashboardResponse.builder()
                .totalUsers(activeUsers + inactiveUsers)
                .activeUsers(activeUsers)
                .inactiveUsers(inactiveUsers)
                .totalProperties(
                        published + drafts + suspended
                                + archived + rented + sold
                )
                .publishedProperties(published)
                .draftProperties(drafts)
                .suspendedProperties(suspended)
                .archivedProperties(archived)
                .rentedProperties(rented)
                .soldProperties(sold)
                .pendingEnquiries(engagementRepository.countPendingEnquiries())
                .pendingViewingRequests(engagementRepository.countPendingViewings())
                .openReports(engagementRepository.countOpenReports())
                .build();
    }
}