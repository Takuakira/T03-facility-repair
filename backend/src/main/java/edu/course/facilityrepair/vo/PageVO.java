package edu.course.facilityrepair.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

public record PageVO<T>(List<T> records, long total, long page, long size) {

    public static <T> PageVO<T> from(IPage<T> result) {
        return new PageVO<>(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }
}
