/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {describe, expect, it} from 'vitest';

import escapeHTML from './escapeHTML';

describe('[MOD-ESCAPEHTML] escapeHTML', () => {
	it('replaces every markup character with its entity', () => {
		expect(escapeHTML(`<img src="x" onerror='a()'> & co`)).toBe(
			'&lt;img src=&quot;x&quot; onerror=&#39;a()&#39;&gt; &amp; co'
		);
	});

	it('leaves other text untouched', () => {
		expect(escapeHTML('Acme Corp 2.0')).toBe('Acme Corp 2.0');
	});
});
