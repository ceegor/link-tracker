package backend.academy.linktracker.scrapper.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class PreviewUtilsTest {

    @Test
    void normalizePreview_returnsDashForNull() {
        assertThat(PreviewUtils.normalizePreview(null)).isEqualTo("-");
    }

    @Test
    void normalizePreview_returnsTrimmedValue() {
        assertThat(PreviewUtils.normalizePreview("  hello  ")).isEqualTo("hello");
    }

    @Test
    void normalizePreview_truncatesLongTextTo200Chars() {
        String input = "a".repeat(250);

        String result = PreviewUtils.normalizePreview(input);

        assertThat(result).hasSize(200);
        assertThat(result).isEqualTo("a".repeat(200));
    }

    @Test
    void normalizePreview_removesHtmlTags() {
        String input = "<p>Hello <b>world</b></p>";

        String result = PreviewUtils.normalizePreview(input);

        assertThat(result).isEqualTo("Hello world");
    }

    @Test
    void normalizePreview_collapsesWhitespace() {
        String input = "Hello \n   world\t\tfrom   test";

        String result = PreviewUtils.normalizePreview(input);

        assertThat(result).isEqualTo("Hello world from test");
    }
}
