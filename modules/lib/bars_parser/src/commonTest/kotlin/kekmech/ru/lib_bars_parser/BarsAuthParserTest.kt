package kekmech.ru.lib_bars_parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pages here are made up, they repeat the markup of bars.mpei.ru, not anybody's data. */
class BarsAuthParserTest {

    @Test
    fun `reads the sign-in form`() {
        val form = BarsAuthParser.parseLoginForm(LOGIN_PAGE)

        assertEquals("/bars_web/", form.action)
        assertEquals("post", form.method)
        assertEquals("Account", form.accountField)
        assertEquals("Password", form.passwordField)
        assertEquals("RememberMe", form.rememberMeField)
        assertEquals("test-token", form.antiForgeryToken)
        assertEquals("False", form.hiddenFields["StopOpenDefault"])
        assertEquals(setOf("__RequestVerificationToken", "StopOpenDefault", "RememberMe"), form.hiddenFields.keys)
    }

    @Test
    fun `a page without the form is not the sign-in page`() {
        assertFailsWith<BarsParseException> { BarsAuthParser.parseLoginForm("<html><body>Hello</body></html>") }
        assertFailsWith<BarsParseException> {
            BarsAuthParser.parseLoginForm("""<html><body><input type="password" name="p"></body></html>""")
        }
    }

    @Test
    fun `detects the sign-in page and the second factor page`() {
        assertEquals(BarsPageKind.LOGIN, BarsHtmlParser.detectPage(LOGIN_PAGE))
        assertEquals(BarsPageKind.TWO_FACTOR, BarsHtmlParser.detectPage(TWO_FACTOR_TOTP_PAGE))
    }

    @Test
    fun `the second factor page that starts with a one-time code`() {
        val page = BarsAuthParser.parseTwoFactorPage(TWO_FACTOR_TOTP_PAGE)

        assertEquals("/bars_web/Auth/JSON_SendAF2_Code", page.sendCodeUrl)
        assertEquals(BarsTwoFactorKind.TOTP, page.default.kind)
        assertEquals("5", page.default.tid)
        assertEquals(6, page.default.codeLength)
        assertEquals("btnSend", page.default.buttonId)
        assertEquals("Войти по одноразовому коду", page.default.caption)
        assertNull(page.error)

        assertEquals(listOf(BarsTwoFactorKind.TOTP, BarsTwoFactorKind.MAX), page.providers.map { it.kind })
        val max = page.providers.last()
        assertEquals("btnSend3", max.buttonId)
        assertEquals("3", max.tid)
        assertEquals(4, max.codeLength)
    }

    @Test
    fun `the second factor page with messengers only`() {
        val page = BarsAuthParser.parseTwoFactorPage(TWO_FACTOR_MESSENGERS_PAGE)

        assertEquals(
            listOf(BarsTwoFactorKind.MAX, BarsTwoFactorKind.VK, BarsTwoFactorKind.TELEGRAM),
            page.providers.map { it.kind },
        )
        assertEquals(BarsTwoFactorKind.MAX, page.default.kind)
        assertEquals("3", page.default.tid)
    }

    @Test
    fun `provider 5 with a short code is an e-mail`() {
        val page = BarsAuthParser.parseTwoFactorPage(
            """<a id="b" onclick="af2_code_send('b', '/bars_web/Auth/JSON_SendAF2_Code', '5', '4');" data-text="Код">x</a>""",
        )

        assertEquals(BarsTwoFactorKind.EMAIL, page.default.kind)
        assertEquals("/bars_web/Auth/JSON_SendAF2_Code", page.sendCodeUrl)
    }

    @Test
    fun `a page without af2_code_send is not the second factor page`() {
        assertFailsWith<BarsParseException> { BarsAuthParser.parseTwoFactorPage(LOGIN_PAGE) }
    }

    @Test
    fun `reads the error that a page shows`() {
        assertEquals("Пользователь не найден", BarsAuthParser.parseFormError(LOGIN_PAGE_WITH_ERROR))
        assertEquals(
            "Некорректный код подтверждения",
            BarsAuthParser.parseTwoFactorPage(TWO_FACTOR_PAGE_WITH_ERROR).error,
        )
        assertNull(BarsAuthParser.parseFormError(LOGIN_PAGE))
    }

    @Test
    fun `reads the answer to a request for a code`() {
        val ok = BarsAuthParser.parseSendCodeResult("""{"success":true,"message":"Сообщение отправлено в 'MAX'"}""")
        assertEquals(true, ok.success)
        assertEquals("Сообщение отправлено в 'MAX'", ok.message)

        val failed = BarsAuthParser.parseSendCodeResult("""{"success":false,"message":"Слишком часто"}""")
        assertFalse(failed.success == true)
        assertEquals("Слишком часто", failed.message)

        val garbage = BarsAuthParser.parseSendCodeResult("<html></html>")
        assertNull(garbage.success)
        assertNull(garbage.message)
    }

    @Test
    fun `reads the code entry form and the providers of the live page`() {
        assertEquals(BarsPageKind.TWO_FACTOR, BarsHtmlParser.detectPage(TWO_FACTOR_LIVE_PAGE))

        val page = BarsAuthParser.parseTwoFactorPage(TWO_FACTOR_LIVE_PAGE)

        val form = assertNotNull(page.form)
        assertEquals("/bars_web/Auth/LoginCode", form.action)
        assertEquals("AF2_Code", form.codeField)
        assertEquals(6, form.codeLength)
        assertEquals(
            setOf("__RequestVerificationToken", "StopOpenDefault", "Account", "RememberMe"),
            form.hiddenFields.keys,
        )
        assertEquals("test-user", form.hiddenFields["Account"])

        // the definition of af2_code_send in the script is not a call
        assertEquals(BarsTwoFactorKind.TOTP, page.default.kind)
        assertEquals(6, page.default.codeLength)
        assertEquals(listOf(BarsTwoFactorKind.TOTP, BarsTwoFactorKind.MAX), page.providers.map { it.kind })
        assertNull(page.error)
    }

    @Test
    fun `the second factor page without the code form has no form`() {
        assertNull(BarsAuthParser.parseTwoFactorPage(TWO_FACTOR_TOTP_PAGE).form)
    }

    @Test
    fun `tells how long to wait when a code was sent just now`() {
        val tooSoon = BarsAuthParser.parseSendCodeResult("""{"success":false,"error":"Повторный код можно отправить через 29 сек."}""")

        assertEquals(29, tooSoon.retryAfterSeconds)
        assertNull(BarsAuthParser.parseSendCodeResult("""{"success":false,"error":"Код уже отправлен"}""").retryAfterSeconds)
        assertNull(BarsAuthParser.parseSendCodeResult("""{"success":true,"message":"ok"}""").retryAfterSeconds)
    }

    @Test
    fun `reads the error of a refused request for a code`() {
        val refused = BarsAuthParser.parseSendCodeResult("""{"success":false,"error":"Код уже отправлен"}""")

        assertEquals(false, refused.success)
        assertEquals("Код уже отправлен", refused.error)
        assertNull(refused.message)
        assertNull(BarsAuthParser.parseSendCodeResult("""{"success":true,"message":"ok","error":null}""").error)
    }

    @Test
    fun `ignores nested objects and arrays with duplicate field names`() {
        val json = """
            {
                "data": {
                    "success": false,
                    "message": "nested message",
                    "error": "nested error",
                    "items": [{"success": false, "message": "deep"}]
                },
                "raw": "{\"success\":false,\"error\":\"quoted\"}",
                "success": true,
                "message": "top level"
            }
        """.trimIndent()

        val result = BarsAuthParser.parseSendCodeResult(json)

        assertEquals(true, result.success)
        assertEquals("top level", result.message)
        assertNull(result.error)
    }

    @Test
    fun `decodes unicode cyrillic surrogate pairs and standard escapes`() {
        val json = """{"success":true,"message":"\u041a\u043e\u0434 \u043e\u0442\u043f\u0440\u0430\u0432\u043b\u0435\u043d\n\t\"MAX\"\\\/ok\b\f\r \uD834\uDD1E"}"""

        val result = BarsAuthParser.parseSendCodeResult(json)

        assertEquals(true, result.success)
        assertEquals("Код отправлен\n\t\"MAX\"\\/ok\b\u000C\r \uD834\uDD1E", result.message)
        assertNull(result.error)
    }

    @Test
    fun `decodes escaped top level field names`() {
        val json = """{"\u0073uccess":true,"\u006dessage":"ok","\u0065rror":"warn"}"""

        val result = BarsAuthParser.parseSendCodeResult(json)

        assertEquals(true, result.success)
        assertEquals("ok", result.message)
        assertEquals("warn", result.error)
    }

    @Test
    fun `handles arbitrary whitespace and missing or non matching typed fields`() {
        val result = BarsAuthParser.parseSendCodeResult(
            " \t\r\n { \n \"success\" \t : true , \r\n \"count\" : -12.5e+2 , \"flag\" : null } \n ",
        )
        assertEquals(true, result.success)
        assertNull(result.message)
        assertNull(result.error)

        val wrongTypes = BarsAuthParser.parseSendCodeResult(
            """{"success":"true","message":123,"error":false}""",
        )
        assertNull(wrongTypes.success)
        assertNull(wrongTypes.message)
        assertNull(wrongTypes.error)

        val nestedWrongTypes = BarsAuthParser.parseSendCodeResult(
            """{"success":{"nested":true},"message":["a","b"],"error":null}""",
        )
        assertNull(nestedWrongTypes.success)
        assertNull(nestedWrongTypes.message)
        assertNull(nestedWrongTypes.error)
    }

    @Test
    fun `handles empty object and duplicate top level keys`() {
        val empty = BarsAuthParser.parseSendCodeResult("{}")
        assertNull(empty.success)
        assertNull(empty.message)
        assertNull(empty.error)

        val overwritten = BarsAuthParser.parseSendCodeResult("""{"success":false,"message":"old","success":true,"message":""}""")
        assertEquals(true, overwritten.success)
        assertEquals("", overwritten.message)
        assertNull(overwritten.error)
    }

    @Test
    fun `returns nulls for empty blank non object and malformed json`() {
        val samples = listOf(
            "",
            "   \t\n  ",
            """[{"success":true,"message":"array"}]""",
            """"just a string"""",
            "true",
            "123",
            "null",
            """{"success":true""",
            """{"success":true,}""",
            """{"success":true} trailing""",
            """{success:true}""",
            """{"success":tru}""",
            """{"success":true,"message":"unterminated}""",
            """{"a":01,"success":true}""",
            """{"a":1.,"success":true}""",
            """{"a":1e,"success":true}""",
            """{"success":true,"raw":"bad\ncontrol"}""".replace("\\n", "\n"),
        )

        samples.forEach { sample ->
            val result = BarsAuthParser.parseSendCodeResult(sample)
            assertNull(result.success, "Expected null success for: $sample")
            assertNull(result.message, "Expected null message for: $sample")
            assertNull(result.error, "Expected null error for: $sample")
        }
    }

    @Test
    fun `returns nulls for invalid escapes and excessive nesting depth`() {
        val invalidEscapes = listOf(
            """{"success":true,"message":"\x41"}""",
            """{"success":true,"message":"\u123"}""",
            """{"success":true,"message":"\u123Z"}""",
            """{"success":true,"message":"\uD834"}""",
            """{"success":true,"message":"\uD834\u0041"}""",
            """{"success":true,"message":"\uDD1E"}""",
        )

        invalidEscapes.forEach { sample ->
            val result = BarsAuthParser.parseSendCodeResult(sample)
            assertNull(result.success, "Expected null success for: $sample")
            assertNull(result.message, "Expected null message for: $sample")
            assertNull(result.error, "Expected null error for: $sample")
        }

        val depth = 80
        val deepJson = """{"a":""" + "[".repeat(depth) + "]".repeat(depth) + ""","success":true}"""
        val deepResult = BarsAuthParser.parseSendCodeResult(deepJson)
        assertNull(deepResult.success)
        assertNull(deepResult.message)
        assertNull(deepResult.error)
    }

    @Test
    fun `a page after the sign-in is the marks page and not the form`() {
        assertTrue(BarsHtmlParser.detectPage("""<div id="div-Student_SemesterSheet__Mark"></div>""") == BarsPageKind.MARKS)
    }

    private companion object {

        const val LOGIN_PAGE = """
<html><head><title>БАРС МЭИ</title></head><body>
<div class="form-signin"><span class="h2">БАРС МЭИ</span>
<form action="/bars_web/" class="mt-3" method="post">
  <input name="__RequestVerificationToken" type="hidden" value="test-token">
  <input data-val="true" id="StopOpenDefault" name="StopOpenDefault" type="hidden" value="False">
  <div class="offset-1 col-10"><div class="input-group"><span class="input-group-text"><i class="fa fa-user"></i></span>
    <input autocomplete="true" class="form-control" id="Account" name="Account" placeholder="Введите логин" type="text" value=""></div>
    <span class="field-validation-valid" data-valmsg-for="Account"></span></div>
  <div class="offset-1 col-10 mt-2"><div class="input-group"><span class="input-group-text"><i class="fa fa-key"></i></span>
    <input autocomplete="false" class="form-control" id="Password" name="Password" placeholder="Введите пароль" type="password">
    <button type="button" class="btn btn-light icc-pwd-toggle"></button></div>
    <span class="field-validation-valid" data-valmsg-for="Password"></span></div>
  <div class="offset-1 col-10 mt-2"><button id="btnLogin" type="button" class="btn btn-primary w-100">Войти</button></div>
  <div><input id="RememberMe" name="RememberMe" type="checkbox" value="true"><input name="RememberMe" type="hidden" value="false"> Запомнить меня</div>
  <a href="/help">2-х факторная аутентификация (обновлено)</a>
</form></div>
</body></html>
"""

        const val LOGIN_PAGE_WITH_ERROR = """
<html><body><div class="alert alert-danger">Пользователь не найден</div>
<form action="/bars_web/" method="post">
  <input name="Account" type="text"><input name="Password" type="password">
</form></body></html>
"""

        const val TWO_FACTOR_TOTP_PAGE = """
<html><body>
<script>
    af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '5', '6');
</script>
<a id="btnSend" href="#" onclick="af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '5', '6');" data-text="Войти по одноразовому коду">Код</a>
<a id="btnSend3" href="#" onclick="af2_code_send('btnSend3', '/bars_web/Auth/JSON_SendAF2_Code', '3', '4');" data-text="Отправить повторно через МАКС">МАКС</a>
</body></html>
"""

        // The markup of the page that bars.mpei.ru shows after the login and the password (values are made up)
        const val TWO_FACTOR_LIVE_PAGE = """
<html><body>
<div class="form-signin"><span class="h2">БАРС МЭИ</span>
<form action="/bars_web/Auth/LoginCode" class="mt-3" method="post">
  <input name="__RequestVerificationToken" type="hidden" value="test-token">
  <input data-val="true" id="StopOpenDefault" name="StopOpenDefault" type="hidden" value="False">
  <input data-val="true" id="Account" name="Account" type="hidden" value="test-user">
  <input data-val="true" id="RememberMe" name="RememberMe" type="hidden" value="False">
  <div class="offset-1 col-10"><b>Введите код подтверждения</b></div>
  <div class="offset-sm-1 col-sm-10 mt-2"><div class="input-group"><span class="input-group-text"><i class="fa fa-lock"></i></span>
    <input id="AF2_Code" name="AF2_Code" type="text" class="form-control" maxlength="6" placeholder="Код подтверждения" autocomplete="off"></div></div>
  <div class="offset-sm-1 col-sm-10 mt-2"><button id="btnLogin" type="button" class="btn btn-primary w-100" onclick="login();">Войти</button></div>
  <div class="offset-sm-1 col-sm-10 mt-2"><div class="d-flex"><a href="/bars_web/">Назад</a>
    <div><a id="btnSend" href="#" onclick="af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '5', '6');" data-text="Войти по одноразовому коду">Войти по одноразовому коду</a></div>
    <div><a id="btnSend3" href="#" onclick="af2_code_send('btnSend3', '/bars_web/Auth/JSON_SendAF2_Code', '3', '4');" data-text="Отправить повторно через МАКС">Отправить повторно через МАКС</a></div>
  </div></div>
</form></div>
<script>
  window.AUTH_CODE_LENGTH = 4;
  function af2_code_send(btnId, url, tid, af2_len) { window.AUTH_CODE_LENGTH = parseInt(af2_len); url = url + "?tid=" + tid; }
  jQuery(document).ready(function() { af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '5', '6'); });
</script>
</body></html>
"""

        const val TWO_FACTOR_MESSENGERS_PAGE = """
<html><body>
<script>af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '3', '4');</script>
<a id="btnSend" href="#" onclick="af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '3', '4');" data-text="MAX">MAX</a>
<a id="btnSend2" href="#" onclick="af2_code_send('btnSend2', '/bars_web/Auth/JSON_SendAF2_Code', '2', '4');" data-text="VK">VK</a>
<a id="btnSend1" href="#" onclick="af2_code_send('btnSend1', '/bars_web/Auth/JSON_SendAF2_Code', '1', '4');" data-text="Telegram">Telegram</a>
</body></html>
"""

        const val TWO_FACTOR_PAGE_WITH_ERROR = """
<html><body>
<span class="field-validation-error">Некорректный код подтверждения</span>
<script>af2_code_send('btnSend', '/bars_web/Auth/JSON_SendAF2_Code', '5', '6');</script>
</body></html>
"""
    }
}
