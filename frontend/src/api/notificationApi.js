import { notificationClient } from './axios'

// GET /notification-api/notifications/order/FS-XXXX   (goes to Notification Service)
export function getNotificationsByOrder(orderNumber) {
  return notificationClient.get(`/notifications/order/${orderNumber}`)
}
