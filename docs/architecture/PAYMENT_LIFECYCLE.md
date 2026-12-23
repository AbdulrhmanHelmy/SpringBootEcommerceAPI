# Payment lifecycle

Orders begin with one pending payment matching the order amount and currency. The owner can select TEST or CASH_ON_DELIVERY while the order is new. The demonstration confirmation transitions the selected test payment from PENDING to PAID. An administrator records collection of cash after shipment. Repeated confirmation returns the existing paid result. Payment selection and confirmation share the order lock. The administration reconciliation endpoint compares owner, currency and amount with the order.

A pending payment becomes FAILED upon cancellation; a paid demonstration payment becomes REFUNDED. A delivered order may be returned by an administrator, after receiving the goods and confirming any manual cash refund. Stock restoration and refund state change commit together. The TEST method simulates settlement and refund in the database. COD collection and refund records represent operator-confirmed physical transactions.

The payment method policies centralize confirmation and refund eligibility. PayPal remains a historical enum value with no active payment adapter. Provider integration and signed webhooks require a configured sandbox account and provider credentials. No gateway transactions are executed by the current application. The existing Cloudinary and SMTP integrations use external configuration; test suites mock those services.
