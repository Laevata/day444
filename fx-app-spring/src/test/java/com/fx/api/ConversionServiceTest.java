package com.fx.api;

import com.fx.api.model.Rate;
import com.fx.api.repo.RateRepository;
import com.fx.api.service.ConversionService;
import com.fx.api.service.UnknownPairException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversionServiceTest {

    @Mock
    private RateRepository repo;

    @Test
    void convertsAndRoundsToTwoDecimals() {
        // 隔离数据库：仓库返回固定汇率，专注验证换汇与舍入逻辑。
        when(repo.findLatestForPair("EUR", "USD"))
                .thenReturn(Optional.of(new Rate(1, "EUR", "USD", 1.0818, LocalDate.of(2026, 1, 12), null)));

        var result = new ConversionService(repo).convert("EUR", "USD", 123.45);

        // 123.45 * 1.0818 = 133.54821，服务应按两位小数舍入。
        assertEquals(133.55, result.converted(), 1e-9);
        assertEquals("EUR/USD", result.pair());
        // 手续费按已舍入 converted 的 1% 计算，再舍入两位。
        assertEquals(1.34, result.fee(), 1e-9);
        assertEquals(132.21, result.net(), 1e-9);
    }

    @Test
    void unknownPairThrows() {
        // 未知币对应抛业务异常，而不是返回错误数值。
        when(repo.findLatestForPair("AAA", "BBB")).thenReturn(Optional.empty());

        assertThrows(UnknownPairException.class,
                () -> new ConversionService(repo).convert("AAA", "BBB", 10));
    }
}


