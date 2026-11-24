package com.discpedia.controller.v1;

import com.discpedia.exception.V1ApiException;
import org.springframework.http.HttpStatus;

final class P2ApiContract {

	static final String STATUS = "[2학기 구현 범위: 구현 전]";
	static final String DESCRIPTION = STATUS + " 요청·응답 계약만 공개합니다. 현재 호출 시 501 P2_NOT_IMPLEMENTED를 반환합니다.";
	static final String ERROR_EXAMPLE = """
			{
			  "success": false,
			  "message": "[2학기 구현 범위: 구현 전]",
			  "data": {
			    "status": 501,
			    "error": "Not Implemented",
			    "errorCode": "P2_NOT_IMPLEMENTED",
			    "path": "/api/v1/me/price-alerts",
			    "fieldErrors": {}
			  },
			  "timestamp": "2026-10-01T00:00:00Z"
			}
			""";

	private P2ApiContract() {
	}

	static V1ApiException notImplemented() {
		return new V1ApiException(HttpStatus.NOT_IMPLEMENTED, "P2_NOT_IMPLEMENTED", STATUS);
	}
}
