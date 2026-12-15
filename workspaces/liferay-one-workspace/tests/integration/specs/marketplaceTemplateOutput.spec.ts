/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {APIRequestContext, expect} from '@playwright/test';

import {sitePath, uniqueName} from '../../e2e/utils/environmentUtils';
import {apiTest as test} from '../fixtures/apiTest';
import {APIHelpers} from '../helpers/APIHelpers';

const CATALOG_EXTERNAL_REFERENCE_CODE = 'LIFERAY_INC_CATALOG';

const CHANNEL_EXTERNAL_REFERENCE_CODE = 'LIFERAY_ONE_CHANNEL';

const MARKUP = '<img src=x onerror=alert(document.domain)>';

const SITE_EXTERNAL_REFERENCE_CODE = 'LIFERAY_ONE';

type ProductSpecification = {
	specificationKey: string;
	value: string;
};

async function addProduct(
	api: APIHelpers,
	name: string,
	productSpecifications: ProductSpecification[]
): Promise<{externalReferenceCode: string; slug: string}> {
	const {id: catalogId} = await api.get<{id: number}>(
		`/o/headless-commerce-admin-catalog/v1.0/catalog/by-externalReferenceCode/${CATALOG_EXTERNAL_REFERENCE_CODE}?fields=id`
	);

	const slug = uniqueName('template output')
		.toLowerCase()
		.replaceAll(' ', '-');

	const {externalReferenceCode} = await api.post<{
		externalReferenceCode: string;
	}>(
		'/o/headless-commerce-admin-catalog/v1.0/products?fields=externalReferenceCode',
		{
			active: true,
			catalogId,
			externalReferenceCode: slug.toUpperCase(),
			name: {en_US: name},
			productSpecifications: productSpecifications.map(
				({specificationKey, value}) => ({
					specificationKey,
					value: {en_US: value},
				})
			),
			productType: 'virtual',
			urls: {en_US: slug},
		}
	);

	return {externalReferenceCode, slug};
}

async function getHTML(
	guest: APIRequestContext,
	slug: string
): Promise<string> {
	const response = await guest.get(sitePath(`/p/${slug}`));

	expect(response.ok()).toBeTruthy();

	return response.text();
}

async function useSolutionsDetail(
	api: APIHelpers,
	productExternalReferenceCode: string
): Promise<void> {
	const {items} = await api.get<{
		items: Array<{name: string; uuid: string}>;
	}>(
		`/o/headless-admin-site/v1.0/sites/${SITE_EXTERNAL_REFERENCE_CODE}/display-page-templates?fields=name,uuid&pageSize=100`
	);

	const displayPageTemplate = items.find(
		({name}) => name === 'Solutions Detail'
	);

	expect(displayPageTemplate).toBeDefined();

	await api.post(
		`/o/headless-commerce-admin-channel/v1.0/channels/by-externalReferenceCode/${CHANNEL_EXTERNAL_REFERENCE_CODE}/product-display-pages`,
		{
			pageTemplateUuid: displayPageTemplate!.uuid,
			productExternalReferenceCode,
		}
	);
}

test.describe('[FLOW-MARKETPLACE-TEMPLATE-OUTPUT] Marketplace template output', () => {
	const externalReferenceCodes: string[] = [];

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
	});

	test('[FLOW-MARKETPLACE-TEMPLATE-OUTPUT] the App Detail page renders a product name and its specifications as text', async ({
		api,
	}) => {
		const name = `${uniqueName('Template Output')} "${MARKUP}`;

		const {externalReferenceCode, slug} = await addProduct(api, name, [
			{
				specificationKey: 'app-documentation-url',
				value: 'javascript:alert(document.domain)',
			},
			{
				specificationKey: 'developer-name',
				value: `Developer "${MARKUP}`,
			},
			{specificationKey: 'license', value: `License ${MARKUP}`},
			{
				specificationKey: 'source-code-url',
				value: 'javascript:alert(document.domain)',
			},
			{
				specificationKey: 'support-email-address',
				value: '`${alert(document.domain)}`"><img src=x>@example.com',
			},
		]);

		externalReferenceCodes.push(externalReferenceCode);

		const html = await getHTML(guest, slug);

		expect(html).not.toContain(MARKUP);
		expect(html).not.toContain('javascript:alert');
		expect(html).not.toContain('"><img src=x>');
		expect(html).toMatch(/Developer (&#0?34;|&quot;|")&lt;img/);
		expect(html).toContain('License &lt;img');
		expect(html).toContain('id="marketplaceAppDetailsPublisherSupport"');
	});

	test('[FLOW-MARKETPLACE-TEMPLATE-OUTPUT] the Solutions Detail page reads the solution blocks as JSON only', async ({
		api,
	}) => {
		const expression = uniqueName('evaluated').replaceAll(' ', '-');

		const {externalReferenceCode, slug} = await addProduct(
			api,
			uniqueName('Template Output Solution'),
			[
				{
					specificationKey: 'solution-details-blocks',
					value: `[{"content": {"description": "Description", "title": "${expression}-" + (6 * 7)}, "type": "text-block"}]`,
				},
			]
		);

		externalReferenceCodes.push(externalReferenceCode);

		await useSolutionsDetail(api, externalReferenceCode);

		expect(await getHTML(guest, slug)).not.toContain(`${expression}-42`);

		const title = uniqueName('Block Title');

		const {
			externalReferenceCode: jsonExternalReferenceCode,
			slug: jsonSlug,
		} = await addProduct(api, uniqueName('Template Output Solution'), [
			{
				specificationKey: 'solution-details-blocks',
				value: JSON.stringify([
					{
						content: {
							description: 'Description',
							title: `${title} ${MARKUP}`,
						},
						type: 'text-block',
					},
				]),
			},
		]);

		externalReferenceCodes.push(jsonExternalReferenceCode);

		await useSolutionsDetail(api, jsonExternalReferenceCode);

		const html = await getHTML(guest, jsonSlug);

		expect(html).toContain(`${title} &lt;img`);
		expect(html).not.toContain(MARKUP);
	});
});
