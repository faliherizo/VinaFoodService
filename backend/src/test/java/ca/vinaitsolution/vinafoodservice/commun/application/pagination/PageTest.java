package ca.vinaitsolution.vinafoodservice.commun.application.pagination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageTest {

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "20, 1", "21, 2"})
    void doitCompterLesPagesAuPlafond(long total, long pagesAttendues) {
        // Arrange
        Page<String> page = new Page<>(List.of(), 1, 20, total);

        // Act
        long pages = page.totalPages();

        // Assert
        assertThat(pages).isEqualTo(pagesAttendues);
    }

    @Test
    void doitConvertirLesElementsEnConservantLaPagination() {
        // Arrange
        Page<Integer> page = new Page<>(List.of(1, 2), 2, 10, 12);

        // Act
        Page<String> convertie = page.convertir(String::valueOf);

        // Assert
        assertThat(convertie).isEqualTo(new Page<>(List.of("1", "2"), 2, 10, 12));
    }
}
