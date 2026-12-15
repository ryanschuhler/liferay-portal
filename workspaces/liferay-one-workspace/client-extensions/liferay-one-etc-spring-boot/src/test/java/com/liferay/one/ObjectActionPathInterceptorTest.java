/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.one;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2Util;

import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Ryan Schuhler
 */
@DisplayName("[CLS-OBJECTACTIONPATHINTERCEPTOR] ObjectActionPathInterceptor")
public class ObjectActionPathInterceptorTest {

	@BeforeEach
	public void setUp() {
		ReflectionTestUtils.setField(
			_objectActionPathInterceptor, "_lxcDXPMainDomain",
			"localhost:8080");
		ReflectionTestUtils.setField(
			_objectActionPathInterceptor, "_lxcDXPServerProtocol", "http");

		_liferayOAuth2UtilMockedStatic.when(
			() -> LiferayOAuth2Util.getClientId(
				"liferay-one-etc-spring-boot-object-action-oahs",
				"localhost:8080", "http")
		).thenReturn(
			_OBJECT_ACTION_CLIENT_ID
		);
	}

	@AfterEach
	public void tearDown() {
		_liferayOAuth2UtilMockedStatic.close();

		SecurityContextHolder.clearContext();
	}

	@Test
	public void testPreHandleAcceptsObjectActionTokenOnObjectActionPath()
		throws Exception {

		_authenticate(_OBJECT_ACTION_CLIENT_ID);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		Assertions.assertTrue(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/object/action/user/delete"),
				mockHttpServletResponse, null));
		Assertions.assertEquals(
			HttpServletResponse.SC_OK, mockHttpServletResponse.getStatus());
	}

	@Test
	public void testPreHandleAcceptsUserAgentTokenOutsideObjectActionPath()
		throws Exception {

		_authenticate(_USER_AGENT_CLIENT_ID);

		Assertions.assertTrue(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/accounts"),
				new MockHttpServletResponse(), null));
	}

	@Test
	public void testPreHandleAllowsRequestWithoutTokenOutsideObjectActionPath()
		throws Exception {

		Assertions.assertTrue(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/ready"),
				new MockHttpServletResponse(), null));
	}

	@Test
	public void testPreHandleRefreshesChangedObjectActionClientId()
		throws Exception {

		_authenticate(_OBJECT_ACTION_CLIENT_ID);

		ReflectionTestUtils.setField(
			_objectActionPathInterceptor, "_objectActionClientId",
			"liferay-one-etc-spring-boot-object-action-oahs-old-client-id");

		Assertions.assertTrue(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/object/action/account/delete"),
				new MockHttpServletResponse(), null));
	}

	@Test
	public void testPreHandleRejectsObjectActionPathWhenClientIdIsUnknown()
		throws Exception {

		_liferayOAuth2UtilMockedStatic.when(
			() -> LiferayOAuth2Util.getClientId(
				"liferay-one-etc-spring-boot-object-action-oahs",
				"localhost:8080", "http")
		).thenReturn(
			null
		);

		_authenticate(_OBJECT_ACTION_CLIENT_ID);

		Assertions.assertFalse(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/object/action/account/delete"),
				new MockHttpServletResponse(), null));
	}

	@Test
	public void testPreHandleRejectsObjectActionPathWithoutToken()
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		Assertions.assertFalse(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/object/action/user/delete"),
				mockHttpServletResponse, null));
		Assertions.assertEquals(
			HttpServletResponse.SC_FORBIDDEN,
			mockHttpServletResponse.getStatus());
	}

	@Test
	public void testPreHandleRejectsObjectActionTokenOutsideObjectActionPath()
		throws Exception {

		_authenticate(_OBJECT_ACTION_CLIENT_ID);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		Assertions.assertFalse(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/accounts"),
				mockHttpServletResponse, null));
		Assertions.assertEquals(
			HttpServletResponse.SC_FORBIDDEN,
			mockHttpServletResponse.getStatus());
	}

	@Test
	public void testPreHandleRejectsUserAgentTokenOnObjectActionPath()
		throws Exception {

		_authenticate(_USER_AGENT_CLIENT_ID);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		Assertions.assertFalse(
			_objectActionPathInterceptor.preHandle(
				_createMockHttpServletRequest("/object/action/user/delete"),
				mockHttpServletResponse, null));
		Assertions.assertEquals(
			HttpServletResponse.SC_FORBIDDEN,
			mockHttpServletResponse.getStatus());
	}

	private void _authenticate(String clientId) {
		Jwt jwt = Jwt.withTokenValue(
			"token"
		).header(
			"alg", "RS256"
		).claim(
			"client_id", clientId
		).subject(
			"20404"
		).build();

		SecurityContextHolder.getContext(
		).setAuthentication(
			new JwtAuthenticationToken(jwt)
		);
	}

	private MockHttpServletRequest _createMockHttpServletRequest(
		String servletPath) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("POST", servletPath);

		mockHttpServletRequest.setServletPath(servletPath);

		return mockHttpServletRequest;
	}

	private static final String _OBJECT_ACTION_CLIENT_ID =
		"liferay-one-etc-spring-boot-object-action-oahs-client-id";

	private static final String _USER_AGENT_CLIENT_ID =
		"liferay-one-etc-spring-boot-oaua-client-id";

	private final MockedStatic<LiferayOAuth2Util>
		_liferayOAuth2UtilMockedStatic = Mockito.mockStatic(
			LiferayOAuth2Util.class);
	private final ObjectActionPathInterceptor _objectActionPathInterceptor =
		new ObjectActionPathInterceptor();

}