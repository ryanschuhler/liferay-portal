/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.one.service;

import com.liferay.headless.admin.user.client.custom.field.CustomField;
import com.liferay.headless.admin.user.client.custom.field.CustomValue;
import com.liferay.headless.admin.user.client.dto.v1_0.Account;
import com.liferay.one.exception.AccountExternalReferenceCodeException;
import com.liferay.one.exception.DuplicateAccountException;
import com.liferay.one.salesforce.model.SalesforceAccount;
import com.liferay.one.util.CustomFieldUtil;
import com.liferay.one.util.KeyedLock;

import java.net.URI;

import org.json.JSONObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Amos Fong
 */
@DisplayName("[SVC-ACCOUNTSERVICE] AccountService")
public class AccountServiceTest {

	@Test
	public void testAddAccountAssignsTheExternalReferenceCode()
		throws Exception {

		AccountService accountService = _createAccountService();

		Account account = new Account();

		account.setExternalReferenceCode("ACC-101");
		account.setName(() -> "Acme");

		Mockito.doReturn(
			true
		).when(
			accountService
		).hasDuplicateAccountName(
			"Acme", "ACC-101"
		);

		Assertions.assertThrows(
			DuplicateAccountException.class,
			() -> accountService.addAccount(account));

		Assertions.assertEquals(
			"ACC-101",
			CustomFieldUtil.getString(
				account.getCustomFields(), "assignedExternalReferenceCode"));
	}

	@Test
	public void testAddAccountChecksTheExternalReferenceCode()
		throws Exception {

		AccountService accountService = _createAccountService();

		Account account = new Account();

		account.setExternalReferenceCode("ACC-101");
		account.setName(() -> "Acme");

		Mockito.doReturn(
			true
		).when(
			accountService
		).hasDuplicateAccountName(
			"Acme", "ACC-101"
		);

		Assertions.assertThrows(
			DuplicateAccountException.class,
			() -> accountService.addAccount(account));

		Mockito.verify(
			accountService
		).hasDuplicateAccountName(
			"Acme", "ACC-101"
		);
	}

	@Test
	public void testAddAccountThrowsDuplicateAccountException()
		throws Exception {

		AccountService accountService = _createAccountService();

		Account account = new Account();

		account.setName(() -> "Acme");

		Mockito.doReturn(
			true
		).when(
			accountService
		).hasDuplicateAccountName(
			"Acme", null
		);

		DuplicateAccountException duplicateAccountException =
			Assertions.assertThrows(
				DuplicateAccountException.class,
				() -> accountService.addAccount(account));

		Assertions.assertEquals(
			"An account already exists with the name Acme",
			duplicateAccountException.getMessage());
	}

	@Test
	public void testCheckExternalReferenceCode() throws Exception {
		AccountService accountService = _createAccountService();

		accountService.checkExternalReferenceCode(
			_createAccount("0015g00000ABCDE", null));
		accountService.checkExternalReferenceCode(
			_createAccount("0015g00000ABCDE", "0015g00000ABCDE"));

		AccountExternalReferenceCodeException
			accountExternalReferenceCodeException = Assertions.assertThrows(
				AccountExternalReferenceCodeException.class,
				() -> accountService.checkExternalReferenceCode(
					_createAccount("0015g00000ABCDE", "ACC-101")));

		Assertions.assertEquals(
			"Liferay One did not assign account 7 external reference code " +
				"0015g00000ABCDE",
			accountExternalReferenceCodeException.getMessage());
	}

	@Test
	public void testFetchBillingCountry() throws Exception {
		AccountService accountService = _createAccountService();

		Account account = new Account();

		account.setDefaultBillingAddressId(7L);

		Mockito.doReturn(
			account
		).when(
			accountService
		).fetchAccountByExternalReferenceCode(
			"ACC-101"
		);

		Mockito.doReturn(
			"{\"addressCountry\": \"Ireland\", \"addressType\": \"billing\"}"
		).when(
			accountService
		).fetch(
			Mockito.any(),
			Mockito.eq(
				URI.create("/o/headless-admin-user/v1.0/postal-addresses/7"))
		);

		Mockito.doReturn(
			null
		).when(
			accountService
		).getAuthorization();

		Assertions.assertEquals(
			"Ireland", accountService.fetchBillingCountry("ACC-101"));
	}

	@Test
	public void testFetchBillingCountryWithoutABillingAddress()
		throws Exception {

		AccountService accountService = _createAccountService();

		Mockito.doReturn(
			new Account()
		).when(
			accountService
		).fetchAccountByExternalReferenceCode(
			"ACC-101"
		);

		Mockito.doReturn(
			null
		).when(
			accountService
		).fetchAccountByExternalReferenceCode(
			"ACC-102"
		);

		Assertions.assertNull(accountService.fetchBillingCountry("ACC-101"));
		Assertions.assertNull(accountService.fetchBillingCountry("ACC-102"));
	}

	@Test
	public void testHasChangedExternalReferenceCode() {
		AccountService accountService = _createAccountService();

		Assertions.assertFalse(
			accountService.hasChangedExternalReferenceCode(
				_createAccount("0015g00000ABCDE", null)));
		Assertions.assertFalse(
			accountService.hasChangedExternalReferenceCode(
				_createAccount("0015g00000ABCDE", "0015g00000ABCDE")));
		Assertions.assertTrue(
			accountService.hasChangedExternalReferenceCode(
				_createAccount("0015g00000ABCDE", "ACC-101")));
	}

	@Test
	public void testUpsertAccountSkipsAnAccountWithAChangedExternalReferenceCode()
		throws Exception {

		AccountService accountService = _createAccountService();

		Mockito.doReturn(
			_createAccount("0015g00000ABCDE", "ACC-101")
		).when(
			accountService
		).fetchAccountByExternalReferenceCode(
			"0015g00000ABCDE"
		);

		Assertions.assertThrows(
			AccountExternalReferenceCodeException.class,
			() -> accountService.upsertAccount(
				new SalesforceAccount(
					new JSONObject(
					).put(
						"Id", "0015g00000ABCDE"
					).put(
						"Name", "Acme"
					))));

		Mockito.verify(
			accountService, Mockito.never()
		).getAuthorization();
	}

	private Account _createAccount(
		String externalReferenceCode, String assignedExternalReferenceCode) {

		Account account = new Account();

		account.setExternalReferenceCode(externalReferenceCode);
		account.setId(() -> 7L);

		if (assignedExternalReferenceCode != null) {
			CustomValue customValue = new CustomValue();

			customValue.setData(() -> assignedExternalReferenceCode);

			CustomField customField = new CustomField();

			customField.setCustomValue(() -> customValue);
			customField.setName(() -> "assignedExternalReferenceCode");

			account.setCustomFields(() -> new CustomField[] {customField});
		}

		return account;
	}

	private AccountService _createAccountService() {
		AccountService accountService = Mockito.spy(new AccountService());

		ReflectionTestUtils.setField(
			accountService, "_keyedLock", new KeyedLock());

		return accountService;
	}

}