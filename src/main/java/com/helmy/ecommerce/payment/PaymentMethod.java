package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.order.OrderStatus;

public enum PaymentMethod {
    CASH_ON_DELIVERY {
        @Override
        public boolean canConfirm(OrderStatus status) {
            return status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED;
        }

        @Override
        public boolean canRefund(boolean cashRefundConfirmed) {
            return cashRefundConfirmed;
        }
    },
    PAYPAL {
        @Override
        public boolean canConfirm(OrderStatus status) {
            return false;
        }

        @Override
        public boolean canRefund(boolean cashRefundConfirmed) {
            return false;
        }
    },
    TEST {
        @Override
        public boolean canConfirm(OrderStatus status) {
            return status == OrderStatus.NEW;
        }

        @Override
        public boolean canRefund(boolean cashRefundConfirmed) {
            return true;
        }
    };

    public abstract boolean canConfirm(OrderStatus status);
    public abstract boolean canRefund(boolean cashRefundConfirmed);
}
