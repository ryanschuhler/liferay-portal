/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, oneTest as test} from '../fixtures/oneTest';
import HeadlessAPI, {HeadlessPage} from '../utils/HeadlessAPI';
import {getSiteId, sitePath, uniqueName} from '../utils/environmentUtils';

const CURRENT_URLS = [
	'javascript:alert(document.domain)//',
	'/web/one" onmouseover="alert(document.domain)" x="',
	'//example.com',
];

async function getContentStructureId(
	adminAPI: HeadlessAPI,
	siteId: number
): Promise<number> {
	const {items} = await adminAPI.get<
		HeadlessPage<{id: number; name: string}>
	>(
		`/o/headless-delivery/v1.0/sites/${siteId}/content-structures?search=Article`
	);

	const contentStructure = items.find(({name}) => name === 'Article');

	expect(contentStructure).toBeDefined();

	return contentStructure!.id;
}

async function getVocabularyId(
	adminAPI: HeadlessAPI,
	siteId: number
): Promise<number> {
	const {items} = await adminAPI.get<
		HeadlessPage<{id: number; name: string}>
	>(
		`/o/headless-admin-taxonomy/v1.0/sites/${siteId}/taxonomy-vocabularies?pageSize=100`
	);

	const vocabulary = items.find(({name}) => name === 'Article Categories');

	expect(vocabulary).toBeDefined();

	return vocabulary!.id;
}

test.describe('[FLOW-ARTICLE-SIDE-PANEL] article side panel links', () => {
	let article: {friendlyUrlPath: string; id: number; title: string};
	let taxonomyCategory: {id: number; name: string};

	test.beforeEach(async ({adminAPI}) => {
		const siteId = await getSiteId(adminAPI);

		taxonomyCategory = await adminAPI.post<{id: number; name: string}>(
			`/o/headless-admin-taxonomy/v1.0/taxonomy-vocabularies/${await getVocabularyId(
				adminAPI,
				siteId
			)}/taxonomy-categories`,
			{name: uniqueName('Side Panel Category')}
		);

		const title = uniqueName('Side Panel Article');

		article = await adminAPI.post(
			`/o/headless-delivery/v1.0/sites/${siteId}/structured-contents`,
			{
				contentFields: [
					{
						contentFieldValue: {data: `<p>${title}</p>`},
						name: 'content',
					},
					{
						contentFieldValue: {data: String(taxonomyCategory.id)},
						name: 'category',
					},
				],
				contentStructureId: await getContentStructureId(
					adminAPI,
					siteId
				),
				friendlyUrlPath: title.toLowerCase().replaceAll(' ', '-'),
				title,
				viewableBy: 'Anyone',
			}
		);
	});

	test.afterEach(async ({adminAPI}) => {
		if (article) {
			await adminAPI.deleteIfExists(
				`/o/headless-delivery/v1.0/structured-contents/${article.id}`
			);
		}

		if (taxonomyCategory) {
			await adminAPI.deleteIfExists(
				`/o/headless-admin-taxonomy/v1.0/taxonomy-categories/${taxonomyCategory.id}`
			);
		}
	});

	for (const currentURL of CURRENT_URLS) {
		test(`[FLOW-ARTICLE-SIDE-PANEL] a currentURL of ${currentURL} keeps each article link a path on the site`, async ({
			page,
			signIn,
		}) => {
			await signIn('ADMINISTRATOR');

			const link = page
				.getByRole('navigation', {name: taxonomyCategory.name})
				.getByRole('link', {name: article.title});

			await expect(async () => {
				await page.goto(
					sitePath(
						`/w/${article.friendlyUrlPath}?currentURL=${encodeURIComponent(currentURL)}`
					)
				);

				await expect(link).toBeVisible();
			}).toPass();

			const href = await link.getAttribute('href');

			expect(href).toMatch(/^\/(?![/\\])/);
			expect(href).not.toContain('javascript:');
			expect(
				href!.endsWith(`/w/${article.friendlyUrlPath}`)
			).toBeTruthy();
			expect(await link.getAttribute('onmouseover')).toBeNull();
		});
	}
});
