package in.travel.planner;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
    private final List<Long> ids = List.of(12L,4L,9L);

    @Test void remainderGoesToLowestId() {
        var split = Money.split(new BigDecimal("100"),ids);
        assertEquals(new BigDecimal("33.34"), split.get(4L));
        assertEquals(new BigDecimal("33.33"), split.get(9L));
        assertEquals(new BigDecimal("33.33"), split.get(12L));
    }

    @Test void onePaisaIncludesZeroShares() {
        var split = Money.split(new BigDecimal("0.01"),ids);
        assertEquals(new BigDecimal("0.01"),split.get(4L));
        assertEquals(0,split.get(9L).signum());
        assertEquals(0,split.get(12L).signum());
    }

    @Test void preservesEveryPaisa() {
        for (long i = 1; i <= 1000; i++) {
            var total = BigDecimal.valueOf(i,2);
            assertEquals(total,Money.split(total,ids).values().stream().reduce(BigDecimal.ZERO,BigDecimal::add));
        }
        var max = new BigDecimal("9999999999.99");
        assertEquals(max,Money.split(max,List.of(8L)).get(8L));
    }

    @Test void rejectsBadInput() {
        for (String bad : List.of("-10","0","0.001","10000000000"))
            assertThrows(Problem.class,()->Money.split(new BigDecimal(bad),ids));
        assertThrows(Problem.class,()->Money.split(BigDecimal.ONE,List.of()));
        assertThrows(Problem.class,()->Money.split(BigDecimal.ONE,List.of(4L,4L)));
    }

    @Test void clearsInIdOrderAcrossMultipleCreditors() {
        var net = Map.of(6L,BigDecimal.valueOf(-60),3L,BigDecimal.valueOf(-20),
                         5L,BigDecimal.valueOf(50),1L,BigDecimal.valueOf(30));
        assertEquals(List.of(new Money.Transfer(3,1,BigDecimal.valueOf(20)),
                             new Money.Transfer(6,1,BigDecimal.TEN),
                             new Money.Transfer(6,5,BigDecimal.valueOf(50))),Money.suggest(net));
        assertTrue(Money.suggest(Map.of(1L,BigDecimal.ZERO)).isEmpty());
    }
}
