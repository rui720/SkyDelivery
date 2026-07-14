package com.sky.skyserver.service;

import com.sky.entity.Dish;
import com.sky.exception.BusinessException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.service.impl.DishServiceImpl;
import com.sky.service.OssImageService;
import com.sky.util.OssUtil;
import com.sky.vo.dish.DishDetailVO;
import com.sky.vo.dish.DishPageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 菜品服务单元测试
 * <p>
 * 测试菜品核心操作：起售/停售、查询详情。
 * 使用 Mockito 隔离所有 Mapper 和 OSS 依赖。
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class DishServiceImplTest {

    @Mock
    private DishMapper dishMapper;

    @Mock
    private SetmealDishMapper setmealDishMapper;

    @Mock
    private SetmealMapper setmealMapper;

    @Mock
    private OssImageService ossImageService;

    @Mock
    private OssUtil ossUtil;

    private DishServiceImpl dishService;

    private Dish dish;
    private DishPageVO dishPageVO;

    @BeforeEach
    void setUp() {
        dishService = new DishServiceImpl();

        // 手动注入所有依赖（包括 ServiceImpl 父类的 baseMapper）
        setField(dishService, "dishMapper", dishMapper);
        setField(dishService, "ossImageService", ossImageService);
        setField(dishService, "setmealDishMapper", setmealDishMapper);
        setField(dishService, "setmealMapper", setmealMapper);
        setField(dishService, "ossUtil", ossUtil);
        setField(dishService, "baseMapper", dishMapper);

        dish = new Dish();
        dish.setId(1L);
        dish.setName("宫保鸡丁");
        dish.setStatus(0);
        dish.setImage("dish/test.jpg");

        dishPageVO = new DishPageVO();
        dishPageVO.setId(1L);
        dishPageVO.setName("宫保鸡丁");
        dishPageVO.setImage("dish/test.jpg");
        dishPageVO.setFlavors(List.of("微辣", "中辣"));
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            // 遍历类层级查找字段（处理父类字段如 ServiceImpl.baseMapper）
            java.lang.reflect.Field field = null;
            for (Class<?> clazz = target.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
                try {
                    field = clazz.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    // 继续找父类
                }
            }
            if (field == null) {
                throw new NoSuchFieldException(fieldName + " not found in " + target.getClass().getName());
            }
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field " + fieldName, e);
        }
    }

    // ==================== 起售/停售 ====================

    @Nested
    class ToggleStatus {

        @Test
        void shouldEnableDish_WhenStatusIsSetToOne() {
            when(dishMapper.selectById(dish.getId())).thenReturn(dish);

            dishService.toggleStatus(dish.getId(), 1);

            assertEquals(Integer.valueOf(1), dish.getStatus());
            verify(dishMapper).updateById(dish);
        }

        @Test
        void shouldDisableDish_WhenStatusIsSetToZero() {
            when(dishMapper.selectById(dish.getId())).thenReturn(dish);

            dishService.toggleStatus(dish.getId(), 0);

            assertEquals(Integer.valueOf(0), dish.getStatus());
            verify(dishMapper).updateById(dish);
        }

        @Test
        void shouldThrowException_WhenDishNotFound() {
            when(dishMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> dishService.toggleStatus(999L, 1));
            assertEquals("菜品不存在", ex.getMessage());
            verify(dishMapper, never()).updateById(any(Dish.class));
        }
    }

    // ==================== 查询菜品详情 ====================

    @Nested
    class GetDetailById {

        @Test
        void shouldReturnDetailVO_WhenDishExists() {
            when(dishMapper.selectDetailById(dish.getId())).thenReturn(dishPageVO);
            when(dishMapper.selectFlavorsByDishId(dish.getId())).thenReturn(List.of("微辣", "中辣"));
            when(ossImageService.convertUrl("dish/test.jpg")).thenReturn("http://oss.url/dish/test.jpg");

            DishDetailVO result = dishService.getDetailById(dish.getId());

            assertNotNull(result);
            assertEquals("宫保鸡丁", result.getName());
            assertEquals("http://oss.url/dish/test.jpg", result.getImage());
            assertEquals(2, result.getFlavors().size());
            verify(dishMapper).selectDetailById(dish.getId());
        }

        @Test
        void shouldThrowException_WhenDishNotFound() {
            when(dishMapper.selectDetailById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> dishService.getDetailById(999L));
            assertEquals("菜品不存在", ex.getMessage());
        }

        @Test
        void shouldReturnDetailWithEmptyFlavors_WhenDishHasNoFlavors() {
            when(dishMapper.selectDetailById(dish.getId())).thenReturn(dishPageVO);
            when(dishMapper.selectFlavorsByDishId(dish.getId())).thenReturn(List.of());
            when(ossImageService.convertUrl("dish/test.jpg")).thenReturn("http://oss.url/dish/test.jpg");

            DishDetailVO result = dishService.getDetailById(dish.getId());

            assertNotNull(result);
            assertTrue(result.getFlavors().isEmpty());
        }
    }
}