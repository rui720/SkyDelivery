package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.Employee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 员工表 Mapper 接口
 * </p>
 *
 * @author yr
 * @since 2026-04-17
 */
@Mapper
public interface EmployeeMapper extends BaseMapper<Employee> {

    /**
     * 根据ID查询详情（不含密码）
     */
    @Select("SELECT id, name, username, phone, sex, id_number, status, create_time, update_time " +
            "FROM employee WHERE id = #{id}")
    Employee selectDetailById(@Param("id") Long id);

    /**
     * 重置密码
     */
    @Update("UPDATE employee SET password = #{password}, update_time = NOW(), update_user = #{updateUser} " +
            "WHERE id = #{id}")
    int resetPassword(@Param("id") Long id, @Param("password") String password, @Param("updateUser") Long updateUser);

    /**
     * 检查用户名是否存在（排除指定ID）
     */
    @Select("SELECT COUNT(*) FROM employee WHERE username = #{username} AND id != #{excludeId}")
    int countByUsernameExcludeId(@Param("username") String username, @Param("excludeId") Long excludeId);
}
