/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.one;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2Util;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.Validator;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * @author Ryan Schuhler
 */
@Component
public class ObjectActionPathInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, Object handler)
		throws Exception {

		Jwt jwt = null;

		Authentication authentication = SecurityContextHolder.getContext(
		).getAuthentication();

		if (authentication instanceof
				JwtAuthenticationToken jwtAuthenticationToken) {

			jwt = jwtAuthenticationToken.getToken();
		}

		String path = httpServletRequest.getServletPath();

		boolean objectActionPath = path.startsWith(_PATH_PREFIX_OBJECT_ACTION);

		if (_isObjectActionApplication(jwt, objectActionPath) ==
				objectActionPath) {

			return true;
		}

		if (_log.isWarnEnabled()) {
			String subject = null;

			if (jwt != null) {
				subject = jwt.getSubject();
			}

			_log.warn(
				StringBundler.concat(
					"Refused ", httpServletRequest.getMethod(), " ", path,
					" for a token with subject ", subject,
					" because only the object action application calls ",
					_PATH_PREFIX_OBJECT_ACTION));
		}

		httpServletResponse.sendError(HttpServletResponse.SC_FORBIDDEN);

		return false;
	}

	private String _getObjectActionClientId(boolean refresh) {
		String clientId = _objectActionClientId;

		if ((clientId != null) && !refresh) {
			return clientId;
		}

		long time = System.currentTimeMillis();

		if ((time - _objectActionClientIdLookupTime) < _LOOKUP_INTERVAL) {
			return clientId;
		}

		_objectActionClientIdLookupTime = time;

		String lookupClientId = LiferayOAuth2Util.getClientId(
			_EXTERNAL_REFERENCE_CODE_OBJECT_ACTION, _lxcDXPMainDomain,
			_lxcDXPServerProtocol);

		if (lookupClientId != null) {
			_objectActionClientId = lookupClientId;

			return lookupClientId;
		}

		return clientId;
	}

	private boolean _isObjectActionApplication(Jwt jwt, boolean refresh) {
		if (jwt == null) {
			return false;
		}

		String clientId = jwt.getClaimAsString("client_id");

		if (Validator.isNull(clientId)) {
			return false;
		}

		if (Objects.equals(clientId, _getObjectActionClientId(false))) {
			return true;
		}

		if (!refresh) {
			return false;
		}

		return Objects.equals(clientId, _getObjectActionClientId(true));
	}

	private static final String _EXTERNAL_REFERENCE_CODE_OBJECT_ACTION =
		"liferay-one-etc-spring-boot-object-action-oahs";

	private static final long _LOOKUP_INTERVAL = TimeUnit.MINUTES.toMillis(1);

	private static final String _PATH_PREFIX_OBJECT_ACTION = "/object/action/";

	private static final Log _log = LogFactory.getLog(
		ObjectActionPathInterceptor.class);

	@Value("${com.liferay.lxc.dxp.mainDomain}")
	private String _lxcDXPMainDomain;

	@Value("${com.liferay.lxc.dxp.server.protocol}")
	private String _lxcDXPServerProtocol;

	private volatile String _objectActionClientId;
	private volatile long _objectActionClientIdLookupTime;

}