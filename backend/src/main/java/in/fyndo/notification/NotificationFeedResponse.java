package in.fyndo.notification;

import java.util.List;

public record NotificationFeedResponse(List<NotificationResponse> content, int page, int size,
                                      long totalElements, int totalPages, long unreadCount) { }
