/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

const BASE_URL = 'http://localhost';

const SCHEME_PATTERN = /^[a-z][\d+.a-z-]*:/i;

export function getRouterPath(
	path: string | null | undefined,
	defaultPath: string
) {
	if (path === null || path === undefined || SCHEME_PATTERN.test(path)) {
		return defaultPath;
	}

	try {
		return new URL(path, `${BASE_URL}/`).origin === BASE_URL
			? path
			: defaultPath;
	}
	catch {
		return defaultPath;
	}
}

export default getRouterPath;
