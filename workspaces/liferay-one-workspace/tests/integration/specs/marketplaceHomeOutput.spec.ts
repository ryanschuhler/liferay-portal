/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {APIRequestContext, expect} from '@playwright/test';

import {sitePath, uniqueName} from '../../e2e/utils/environmentUtils';
import {apiTest as test} from '../fixtures/apiTest';
import {APIHelpers} from '../helpers/APIHelpers';

const CATALOG_EXTERNAL_REFERENCE_CODE = 'LIFERAY_INC_CATALOG';

const MARKUP = '<img src=x onerror=alert(document.domain)>';

type WorkflowTask = {
	id: number;
	objectReviewed?: {id: number};
};

async function approveProduct(api: APIHelpers, id: number): Promise<void> {
	const {workflowStatusInfo} = await api.get<{
		workflowStatusInfo?: {code: number};
	}>(
		`/o/headless-commerce-admin-catalog/v1.0/products/${id}?fields=workflowStatusInfo`
	);

	if (workflowStatusInfo?.code === 0) {
		return;
	}

	let workflowTask: WorkflowTask | undefined;

	await expect
		.poll(async () => {
			const {items} = await api.get<{items: WorkflowTask[]}>(
				'/o/headless-admin-workflow/v1.0/workflow-tasks/assigned-to-my-roles?pageSize=100'
			);

			workflowTask = items.find(
				({objectReviewed}) => objectReviewed?.id === id
			);

			return workflowTask;
		})
		.toBeDefined();

	await api.post(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTask!.id}/assign-to-me`,
		{}
	);

	await api.post(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTask!.id}/change-transition`,
		{transitionName: 'approve'}
	);
}

async function getMarketplaceHTML(guest: APIRequestContext): Promise<string> {
	const response = await guest.get(sitePath('/marketplace'));

	expect(response.ok()).toBeTruthy();

	return response.text();
}

test.describe('[FLOW-MARKETPLACE-HOME-OUTPUT] Marketplace home output', () => {
	const externalReferenceCodes: string[] = [];
	const publisherDetailIds: number[] = [];

	let guest: APIRequestContext;

	test.beforeEach(async ({playwright}) => {
		guest = await playwright.request.newContext({
			baseURL: process.env.BASE_URL ?? 'http://localhost:8080',
		});
	});

	test.afterEach(async ({api}) => {
		await guest.dispose();

		for (const externalReferenceCode of externalReferenceCodes.splice(0)) {
			await api.send(
				'delete',
				`/o/headless-commerce-admin-catalog/v1.0/products/by-externalReferenceCode/${externalReferenceCode}`
			);
		}

		for (const publisherDetailId of publisherDetailIds.splice(0)) {
			await api.send(
				'delete',
				`/o/c/publisherdetails/${publisherDetailId}`
			);
		}
	});

	test('[FLOW-MARKETPLACE-HOME-OUTPUT] the Highlights section renders a product name and its specifications as text', async ({
		api,
	}) => {
		const {id: catalogId} = await api.get<{id: number}>(
			`/o/headless-commerce-admin-catalog/v1.0/catalog/by-externalReferenceCode/${CATALOG_EXTERNAL_REFERENCE_CODE}?fields=id`
		);

		const name = uniqueName('Home Output');

		const slug = name.toLowerCase().replaceAll(' ', '-');

		const {externalReferenceCode, id} = await api.post<{
			externalReferenceCode: string;
			id: number;
		}>(
			'/o/headless-commerce-admin-catalog/v1.0/products?fields=externalReferenceCode,id',
			{
				active: true,
				catalogId,
				externalReferenceCode: slug.toUpperCase(),
				name: {en_US: `${name} "${MARKUP}`},
				productSpecifications: [
					{
						specificationKey: 'developer-name',
						value: {en_US: `Developer "${MARKUP}`},
					},
					{
						specificationKey: 'our-selection',
						value: {en_US: 'Highlights'},
					},
					{
						specificationKey: 'price-model',
						value: {en_US: `Price ${MARKUP}`},
					},
				],
				productType: 'virtual',
				urls: {en_US: slug},
			}
		);

		externalReferenceCodes.push(externalReferenceCode);

		await approveProduct(api, id);

		const html = await getMarketplaceHTML(guest);

		expect(html).toContain(`href="/p/${slug}"`);
		expect(html).not.toContain(MARKUP);
		expect(html).toMatch(
			new RegExp(`${name} (&#0?34;|&quot;)&lt;img src=x`)
		);
		expect(html).toMatch(/Developer (&#0?34;|&quot;)&lt;img src=x/);
		expect(html).toContain('Price &lt;img src=x');
	});

	test('[FLOW-MARKETPLACE-HOME-OUTPUT] the publisher section renders a publisher name and its image URL as text', async ({
		api,
	}) => {
		const publisherName = uniqueName('Home Output Publisher');

		const {id} = await api.post<{id: number}>(
			'/o/c/publisherdetails?fields=id',
			{
				publisherName: `${publisherName} ${MARKUP}`,
				publisherProfileImageURL:
					'/image" onerror="alert(document.domain)',
				showOnHomePage: true,
			}
		);

		publisherDetailIds.push(id);

		const html = await getMarketplaceHTML(guest);

		expect(html).not.toContain(MARKUP);
		expect(html).not.toContain('" onerror="');
		expect(html).toContain(`${publisherName} &lt;img src=x`);
	});
});
