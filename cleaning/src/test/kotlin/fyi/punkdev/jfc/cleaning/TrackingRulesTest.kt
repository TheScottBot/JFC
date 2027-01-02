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

    private class SharedLink(val app: String, val kept: String, vararg val tracking: String)

    /** Each of JFC's own rules, on a link that also holds something it has to keep. */
    @TestFactory
    fun `what an app adds on sharing goes, and the rest stays`(): List<DynamicTest> = listOf(
        SharedLink("Instagram", "https://www.instagram.com/p/abc/?img_index=2", "igsi", "stkn", "srtk", "mdxt", "ndid", "ig_rid",
            "dlrf", "psln", "cplk", "rpxt", "obrf", "xtok", "exln", "vrfl", "click_source"),
        SharedLink("Threads", "https://www.threads.com/@a/post/abc?a=1", "xmt", "igshid", "stkn"),
        SharedLink("Threads, old address", "https://www.threads.net/@a/post/abc?a=1", "xmt", "igshid", "stkn"),
        SharedLink("TikTok", "https://www.tiktok.com/@a/video/1?lang=en", "is_from_webapp", "sender_device", "web_id", "sec_uid",
            "sec_user_id", "share_app_id", "share_author_id", "share_item_id", "share_link_id", "share_region",
            "social_share_type", "ug_btm", "trackParams", "tt_from", "embed_source", "enter_method", "refer", "referer_url",
            "referer_video_id"),
        SharedLink("LinkedIn", "https://www.linkedin.com/posts/abc?a=1", "rcm", "midToken", "midSig", "trkEmail", "original_referer"),
        SharedLink("SoundCloud", "https://soundcloud.com/a/b?in=a/sets/c", "si"),
        SharedLink("Reddit", "https://www.reddit.com/r/a/comments/1/b/c/?context=3", "ref"),
        SharedLink("Snapchat", "https://www.snapchat.com/spotlight/abc?locale=en-GB", "share_id"),
        SharedLink("eBay", "https://www.ebay.co.uk/itm/1?var=2", "mkcid", "mkevt", "mkrid", "ssspo", "sssrc", "ssuid", "itmmeta",
            "itmprp", "amdata"),
        SharedLink("an eBay referral", "https://www.ebay.com/itm/1?mkcid=1&mkevt=1&mkrid=2&campid=3", "ssspo", "itmmeta"),
        SharedLink("Etsy", "https://www.etsy.com/uk/listing/1/a?variation0=2", "ref"),
        SharedLink("Temu", "https://www.temu.com/a.html?goods_id=1&sku_id=2", "from_share", "refer_source", "refer_page_id",
            "refer_share_suin", "_oak_page_source", "_x_sessn_id"),
        SharedLink("AliExpress", "https://www.aliexpress.com/item/1.html?aff_fcid=1", "pdp_npi", "pvid", "algo_exp_id",
            "curPageLogUid", "utparam", "utparam-url"),
        SharedLink("Apple Music", "https://music.apple.com/gb/album/a/1?i=2&at=3", "itsct", "itscg"),
        SharedLink("Netflix", "https://www.netflix.com/title/1?a=1", "trkid"),
        SharedLink("Google Maps", "https://www.google.co.uk/maps/place/a/@1,2,3z?entry=ttu", "g_ep", "g_st"),
        SharedLink("Google Maps, short", "https://maps.app.goo.gl/abc?a=1", "g_st"),
        SharedLink("BBC", "https://www.bbc.co.uk/news/articles/a?page=2", "xtor", "ocid", "ns_campaign", "ns_fee", "ns_linkname",
            "ns_mchannel", "ns_source", "at_medium", "at_bbc_team"),
    ).map { shared ->
        DynamicTest.dynamicTest(shared.app) {
            for (name in shared.tracking) assertEquals(shared.kept, rules.cleaned("${shared.kept}&$name=x"), name)
            assertEquals(shared.kept, rules.cleaned(shared.kept), "nothing else goes")
            val elsewhere = "https://example.com/?a=1" + shared.tracking.joinToString("") { name -> "&$name=x" }
            assertEquals(elsewhere, rules.cleaned(elsewhere), "another site may need the same name")
        }
    }

    @Test
    fun `a link to a post on X needs nothing after its address`() {
        for (post in listOf("https://x.com/a/status/1", "https://twitter.com/a/status/1/photo/1", "https://mobile.x.com/i/web/status/1")) {
            for (tracking in listOf("s=20&t=x", "a=x&s=20", "EC=x&s=20", "s=46&wN=x", "a_name_of_tomorrow=x")) {
                assertEquals(post, rules.cleaned("$post?$tracking"))
            }
        }
        for (other in listOf("https://x.com/search?q=a&f=live", "https://x.com/intent/post?text=a", "https://notx.com/a/status/1?a=1",
            "https://x.com.example.com/a/status/1?a=1", "https://example.com/?u=https://x.com/a/status/1")) {
            assertEquals(other, rules.cleaned(other))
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
