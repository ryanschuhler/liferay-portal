/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {describe, expect, it} from 'vitest';

import {getRouterPath} from './getRouterPath';

describe('[MOD-GETROUTERPATH] getRouterPath', () => {
	it('keeps a path that starts with a single slash', () => {
		expect(getRouterPath('/x', '/')).toBe('/x');
		expect(getRouterPath('/ssa?page=2', '/')).toBe('/ssa?page=2');
	});

	it('keeps a relative path', () => {
		expect(getRouterPath('..', '/')).toBe('..');
		expect(getRouterPath('details/5', '/')).toBe('details/5');
	});

	it('returns the default path when there is no path', () => {
		expect(getRouterPath(null, '/')).toBe('/');
		expect(getRouterPath(undefined, '..')).toBe('..');
	});

	it('returns the default path for a path to another host', () => {
		expect(getRouterPath('//evil', '/')).toBe('/');
		expect(getRouterPath('/\\evil', '/')).toBe('/');
		expect(getRouterPath('\\\\evil', '/')).toBe('/');
		expect(getRouterPath(' //evil', '/')).toBe('/');
	});

	it('returns the default path for a URL with a scheme', () => {
		expect(getRouterPath('https://evil', '/')).toBe('/');
		expect(getRouterPath('http://localhost/x', '/')).toBe('/');
		expect(getRouterPath('javascript:alert(1)', '/')).toBe('/');
		expect(getRouterPath('JavaScript:alert(1)', '/')).toBe('/');
		expect(getRouterPath(' javascript:alert(1)', '/')).toBe('/');
		expect(getRouterPath('java\tscript:alert(1)', '/')).toBe('/');
		expect(getRouterPath('data:text/html,x', '/')).toBe('/');
	});
});
