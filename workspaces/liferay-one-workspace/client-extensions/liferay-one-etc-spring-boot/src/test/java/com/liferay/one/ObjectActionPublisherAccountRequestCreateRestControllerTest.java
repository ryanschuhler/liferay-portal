/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.one;

import com.liferay.one.service.PublisherAccountRequestService;

import org.json.JSONObject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Beatriz Costa
 */
public class ObjectActionPublisherAccountRequestCreateRestControllerTest {

	@BeforeEach
	public void setUp() {
		_objectActionPublisherAccountRequestCreateRestController =
			new ObjectActionPublisherAccountRequestCreateRestController();

		ReflectionTestUtils.setField(
			_objectActionPublisherAccountRequestCreateRestController,
			"_publisherAccountRequestService", _publisherAccountRequestService);
	}

	@Test
	public void testPostSendsNotification() throws Exception {
		JSONObject modelJSONObject = new JSONObject(
		).put(
			"emailAddress", "applicant@example.com"
		);

		Mockito.when(
			_publisherAccountRequestService.
				fetchPublisherAccountRequestJSONObject(_CLASS_PK)
		).thenReturn(
			modelJSONObject
		);

		JSONObject payloadJSONObject = new JSONObject(
		).put(
			"classPK", _CLASS_PK
		).put(
			"modelPublisherAccountRequest",
			new JSONObject(
			).put(
				"emailAddress", "forged@example.com"
			)
		);

		_objectActionPublisherAccountRequestCreateRestController.post(
			payloadJSONObject.toString());

		Mockito.verify(
			_publisherAccountRequestService
		).sendNewPublisherRequestNotification(
			modelJSONObject
		);
	}

	@Test
	public void testPostSkipsWhenPublisherAccountRequestIsMissing()
		throws Exception {

		JSONObject payloadJSONObject = new JSONObject(
		).put(
			"classPK", _CLASS_PK
		).put(
			"modelPublisherAccountRequest",
			new JSONObject(
			).put(
				"emailAddress", "forged@example.com"
			)
		);

		_objectActionPublisherAccountRequestCreateRestController.post(
			payloadJSONObject.toString());

		Mockito.verify(
			_publisherAccountRequestService, Mockito.never()
		).sendNewPublisherRequestNotification(
			Mockito.any(JSONObject.class)
		);
	}

	private static final long _CLASS_PK = 12345L;

	private ObjectActionPublisherAccountRequestCreateRestController
		_objectActionPublisherAccountRequestCreateRestController;
	private final PublisherAccountRequestService
		_publisherAccountRequestService = Mockito.mock(
			PublisherAccountRequestService.class);

}