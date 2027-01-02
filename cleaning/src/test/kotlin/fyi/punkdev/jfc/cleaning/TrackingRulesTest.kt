package fyi.punkdev.jfc.cleaning

import java.net.URLEncoder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class TrackingRulesTest {
    private val rules = TrackingRules.bundled

    private class LinkCase(val name: String, val link: String, val cleaned: String)

    private fun unchanged(name: String, link: String) = LinkCase(name, link, link)

    @TestFactory
    fun `links come out clean`(): List<DynamicTest> = listOf(
        LinkCase("tracking goes", "https://example.com/a?utm_source=x&fbclid=y", "https://example.com/a"),
        LinkCase("what is left keeps its order", "https://example.com/?b=1&utm_medium=x&a=2", "https://example.com/?b=1&a=2"),
        LinkCase("names in capitals", "HTTPS://EXAMPLE.com/?UTM_Source=x&A=1", "HTTPS://EXAMPLE.com/?A=1"),
        LinkCase("a name written in percent codes", "https://example.com/?%75tm_source=x&a=1", "https://example.com/?a=1"),
        LinkCase("a name after an encoded question mark", "https://example.com/?%3Futm_source=x&a=1", "https://example.com/?a=1"),
        LinkCase("a name with no value", "https://example.com/?a=1&gclid", "https://example.com/?a=1"),
        LinkCase("tracking in the fragment", "https://example.com/?a=1#utm_source=x&b=2", "https://example.com/?a=1#b=2"),
        LinkCase("a fragment of tracking alone", "https://example.com/#utm_source=x", "https://example.com/"),
        LinkCase("a rule of one site", "https://www.youtube.com/watch?v=abc&feature=share", "https://www.youtube.com/watch?v=abc"),
        LinkCase(
            "a Spotify link as its app copies it",
            "https://open.spotify.com/track/abc?si=x-y_z&utm_source=copy-link&sci=spotify%3Acard-config%3Aabc",
            "https://open.spotify.com/track/abc",
        ),
        LinkCase(
            "every name JFC adds for Spotify",
            "https://open.spotify.com/track/abc?pi=x&dlsi=x&sp_cid=x&sci=x",
            "https://open.spotify.com/track/abc",
        ),
        LinkCase(
            "what a Spotify link needs stays",
            "https://open.spotify.com/episode/abc?si=x&t=90&sci=x&pt=y",
            "https://open.spotify.com/episode/abc?t=90&pt=y",
        ),
        unchanged("the names JFC adds for Spotify, on another site", "https://example.com/?sci=x&pi=3&dlsi=x&sp_cid=x"),
        unchanged("a site that only looks like Spotify", "https://open.spotify.com.example.com/?sci=x"),
        unchanged("a site that only ends like Spotify", "https://notspotify.com/?sci=x"),
        LinkCase(
            "tracking in the path",
            "https://www.amazon.co.uk/Thing/dp/B000000000/ref=sr_1_1?keywords=a&a=1",
            "https://www.amazon.co.uk/Thing/dp/B000000000?a=1",
        ),
        unchanged("an anchor is a place on the page", "https://www.google.com/a#source"),
        unchanged("referral tags are shared on purpose", "https://www.amazon.co.uk/dp/B000000000?tag=person-21"),
        unchanged("a general referral name", "https://example.com/?ref=person"),
        unchanged("a blocked site is only a link", "https://ad.doubleclick.net/a?b=1"),
        unchanged("an exception to the rules", "https://accounts.google.com/o/oauth2/auth?source=x"),
        unchanged("every byte of the rest", "https://example.com/a%2Fb/%7e//;c?d=%20+%c3%A9&&e=&=f?#%2f&g"),
        unchanged("an empty query and fragment", "https://example.com/?#"),
        unchanged("a percent sign that encodes nothing", "https://example.com/?100%=a&b=%zz"),
        LinkCase(
            "an encoded redirect",
            "https://www.google.com/url?q=https%3A%2F%2Fexample.com%2Fa%3Fb%3D1&sa=D&ust=1",
            "https://example.com/a?b=1",
        ),
        LinkCase(
            "a redirect encoded in part, as Google Docs writes them",
            "https://www.google.com/url?q=https://example.com/a%3Fb%3D1%26c%3D2&sa=D",
            "https://example.com/a?b=1&c=2",
        ),
        LinkCase(
            "encoding that belongs to the target",
            "https://l.facebook.com/l.php?u=https%3A%2F%2Fexample.com%2F%3Fq%3Da%2526b&h=x",
            "https://example.com/?q=a%26b",
        ),
        LinkCase(
            "a target encoded twice",
            "https://out.reddit.com/a?url=https%253A%252F%252Fexample.com%252Fa",
            "https://example.com/a",
        ),
        LinkCase(
            "the target is cleaned too",
            "https://l.facebook.com/l.php?u=https%3A%2F%2Fexample.com%2F%3Fa%3D1%26fbclid%3Dx&h=y",
            "https://example.com/?a=1",
        ),
        LinkCase(
            "a redirect in a redirect",
            "https://l.facebook.com/l.php?u=https%3A%2F%2Fwww.google.com%2Furl%3Fq%3Dhttps%253A%252F%252Fexample.com%252F",
            "https://example.com/",
        ),
        LinkCase("a target in the path", "https://www.google.com/amp/s/example.com/a%26b", "https://example.com/a%26b"),
        LinkCase(
            "a space in the target stays encoded",
            "https://www.google.com/url?q=https://example.com/a%20b",
            "https://example.com/a%20b",
        ),
        unchanged("a target that is not a link", "https://out.reddit.com/a?url=javascript%3Aalert(1)"),
        unchanged("a target that is another app", "https://out.reddit.com/a?url=intent%3A%2F%2Fexample.com"),
        unchanged("a target with a hidden line break", "https://out.reddit.com/a?url=https%3A%2F%2Fexample.com%2Fa%0Ab"),
        unchanged("a target that does not decode", "https://out.reddit.com/a?url=https%3A%2F%2Fexample.com%FF"),
    ).map { case ->
        DynamicTest.dynamicTest(case.name) {
            assertEquals(case.cleaned, rules.cleaned(case.link))
            assertEquals(case.cleaned, rules.cleaned(case.cleaned), "cleaning again changes nothing")
        }
    }

    @Test
    fun `a file that is not as expected is refused, not read in part`() {
        for (file in listOf("", "{}", "[]", """{"providers":{"a":{}}}""", """{"providers":{}} x""", """{"providers":{"a":1}}""")) {
            assertThrows(IllegalArgumentException::class.java, { TrackingRules.from(file) }, file)
        }
    }

    private fun redirectTo(target: String) = "https://out.reddit.com/a?url=$target"

    private fun encoded(text: String, times: Int): String =
        if (times == 0) text else encoded(URLEncoder.encode(text, Charsets.UTF_8), times - 1)

    @Test
    fun `cleaning stops after 50 steps, so no link can hold it up`() {
        val target = "https://example.com/a"
        fun redirects(count: Int) = (1..count).fold(target) { link, _ -> redirectTo(link) }
        assertEquals(target, rules.cleaned(redirects(50)))
        assertEquals(redirectTo(target), rules.cleaned(redirects(51)))
    }

    @Test
    fun `a target is read through the redirect's own encoding and five more`() {
        val target = "https://example.com/a"
        assertEquals(target, rules.cleaned(redirectTo(encoded(target, times = 6))))
        val tooDeep = redirectTo(encoded(target, times = 7))
        assertEquals(tooDeep, rules.cleaned(tooDeep))
    }

    @Test
    fun `a tracking name over 200 characters stays`() {
        fun link(length: Int) = "https://example.com/?" + "utm_".padEnd(length, 'a') + "=x"
        assertEquals("https://example.com/", rules.cleaned(link(200)))
        assertEquals(link(201), rules.cleaned(link(201)))
    }
}
