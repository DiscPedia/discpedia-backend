package com.discpedia.dto.v1;

public final class P2ApiEnums {

	private P2ApiEnums() {
	}

	public enum AttendanceStatus {
		PLANNED, ATTENDED
	}

	public enum NotificationType {
		ARTIST_NEW_RELEASE, PREORDER_REMINDER, PRICE_TARGET_REACHED, PRICE_CHANGE, REVIEW_LIKE
	}

	public enum PushPlatform {
		FCM, APNS
	}

	public enum NotificationReadFilter {
		ALL, UNREAD, READ
	}

	public enum PriceAlertCondition {
		AT_OR_BELOW, AT_OR_ABOVE, CHANGE_RATE_UP, CHANGE_RATE_DOWN
	}

	public enum PriceAlertRepeatPolicy {
		ONCE, REPEAT
	}

	public enum MarketPeriod {
		WEEK, MONTH, ALL
	}

	public enum MarketMoverPeriod {
		WEEK, MONTH
	}

	public enum MarketMoverDirection {
		RISE, FALL
	}
}
