package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.service.AddressBookService;
import com.sky.tool.Result;
import com.sky.vo.user.UserAddressDTO;
import com.sky.vo.user.UserAddressVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户端地址簿控制器
 * <p>
 * 提供 C 端用户收货地址的增删改查、设置默认地址等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/address")
@RequiredArgsConstructor
@Tag(name = "C端-地址簿管理", description = "收货地址增删改查、设置默认地址")
public class UserAddressController {

    private final AddressBookService addressBookService;
    private final UserContext userContext;

    @Operation(summary = "查询地址列表")
    @GetMapping("/list")
    public Result<List<UserAddressVO>> list() {
        Long userId = userContext.getCurrentUserId();
        return Result.success(addressBookService.getListByUserId(userId));
    }

    @Operation(summary = "查询默认地址")
    @GetMapping("/default")
    public Result<UserAddressVO> getDefault() {
        Long userId = userContext.getCurrentUserId();
        return Result.success(addressBookService.getDefaultAddress(userId));
    }

    @Operation(summary = "查询地址详情")
    @GetMapping("/detail/{id}")
    public Result<UserAddressVO> detail(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(addressBookService.getById(id, userId));
    }

    @Operation(summary = "新增地址")
    @PostMapping
    public Result<String> add(@RequestBody UserAddressDTO dto) {
        Long userId = userContext.getCurrentUserId();
        addressBookService.addAddress(dto, userId);
        return Result.success("添加成功");
    }

    @Operation(summary = "修改地址")
    @PutMapping
    public Result<String> update(@RequestBody UserAddressDTO dto) {
        Long userId = userContext.getCurrentUserId();
        addressBookService.updateAddress(dto, userId);
        return Result.success("修改成功");
    }

    @Operation(summary = "删除地址")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        addressBookService.deleteAddress(id, userId);
        return Result.success("删除成功");
    }

    @Operation(summary = "设置默认地址")
    @PutMapping("/default/{id}")
    public Result<String> setDefault(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        addressBookService.setDefault(id, userId);
        return Result.success("设置成功");
    }
}