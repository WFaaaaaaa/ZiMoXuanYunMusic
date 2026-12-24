package com.youyun.zymusic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SodaVerifyUrlTest {
    private fun candidate(key: String, url: String) = SodaVerifyUrl.Candidate(key, url)

    @Test
    fun jsResourceBeforeVerifyPagePicksVerifyPage() {
        val picked = SodaVerifyUrl.pick(
            listOf(
                candidate(
                    "url",
                    "https://lf-static.example.com/obj/passport/index.umd.production.js"
                ),
                candidate(
                    "url",
                    "https://passport.douyin.com/passport/safe/verify/?std_verify_token=abc"
                )
            )
        )
        assertEquals(
            "https://passport.douyin.com/passport/safe/verify/?std_verify_token=abc",
            picked
        )
    }

    @Test
    fun onlyJsResourceReturnsEmpty() {
        val picked = SodaVerifyUrl.pick(
            listOf(
                candidate("schema", "https://lf-static.example.com/obj/index.umd.production.js?v=1"),
                candidate("url", "https://cdn.example.com/assets/style.css")
            )
        )
        assertEquals("", picked)
    }

    @Test
    fun schemaVerifyPageBeatsGenericCdnPage() {
        val picked = SodaVerifyUrl.pick(
            listOf(
                candidate("url", "https://lf-headquarters-speed.example-static.com/obj/rc/page.html"),
                candidate("schema", "https://sso.douyin.com/passport/safe/identity/?ticket=abc")
            )
        )
        assertEquals("https://sso.douyin.com/passport/safe/identity/?ticket=abc", picked)
    }

    @Test
    fun staticExtensionsWithQueryAreRejected() {
        assertTrue(SodaVerifyUrl.isStaticResourceUrl("https://a.example.com/x.js?v=123"))
        assertTrue(SodaVerifyUrl.isStaticResourceUrl("https://a.example.com/x.PNG#frag"))
        assertFalse(SodaVerifyUrl.isLoadableVerifyUrl("https://a.example.com/x.woff2"))
        assertTrue(SodaVerifyUrl.isLoadableVerifyUrl("https://passport.example.com/verify/?t=1"))
    }

    @Test
    fun genericUrlOnPassportHostIsPicked() {
        val picked = SodaVerifyUrl.pick(
            listOf(candidate("url", "https://passport.qishui.com/check/?ticket=abc"))
        )
        assertEquals("https://passport.qishui.com/check/?ticket=abc", picked)
    }

    @Test
    fun hostPathNeverContainsQuery() {
        assertEquals(
            "passport.douyin.com/passport/safe/verify/",
            SodaVerifyUrl.hostPath("https://passport.douyin.com/passport/safe/verify/?std_verify_token=secret")
        )
    }

    @Test
    fun sdkUrlPicksScriptCandidateForVerifyComponent() {
        val candidates = listOf(
            candidate("url", "https://lf-static.example.com/obj/passport/index.umd.production.js?v=2"),
            candidate("schema", "https://lf-static.example.com/obj/passport/verify-sdk.js")
        )
        assertEquals("", SodaVerifyUrl.pick(candidates))
        assertEquals(
            "https://lf-static.example.com/obj/passport/verify-sdk.js",
            SodaVerifyUrl.pickSdkUrl(candidates)
        )
    }

    @Test
    fun sdkUrlIgnoresNonScriptCandidates() {
        assertEquals(
            "",
            SodaVerifyUrl.pickSdkUrl(
                listOf(
                    candidate("url", "https://passport.douyin.com/passport/safe/verify/"),
                    candidate("url", "https://cdn.example.com/assets/style.css")
                )
            )
        )
    }
}
