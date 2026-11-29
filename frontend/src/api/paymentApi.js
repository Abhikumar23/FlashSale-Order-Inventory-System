import { paymentClient } from './axios'

export function getPaymentByOrder(orderNumber) {
  return paymentClient.get(`/payments/order/${orderNumber}`)
}
