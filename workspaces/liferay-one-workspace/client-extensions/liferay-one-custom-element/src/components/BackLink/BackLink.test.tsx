/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import {MemoryRouter, Route, Routes} from 'react-router';
import {describe, expect, it} from 'vitest';

import BackLink from './BackLink';

function getHref(path?: string) {
	render(
		<MemoryRouter initialEntries={['/ssa/details/5']}>
			<Routes>
				<Route path="ssa">
					<Route
						element={
							<BackLink path={path}>Back to the List</BackLink>
						}
						path="details/:orderId"
					/>
				</Route>
			</Routes>
		</MemoryRouter>
	);

	return screen.getByRole('link').getAttribute('href');
}

describe('[ROUTE-ADMIN-DETAILS-ORDERID] BackLink', () => {
	it('links to the path that it gets', () => {
		expect(getHref('/account-inspector')).toBe('/account-inspector');
	});

	it('links to the parent path by default', () => {
		expect(getHref()).toBe('/ssa');
	});

	it('links to the parent path for a URL with a scheme', () => {
		expect(getHref('javascript:alert(1)')).toBe('/ssa');
	});

	it('links to the parent path for a path to another host', () => {
		expect(getHref('//evil')).toBe('/ssa');
	});
});
