const areaList = require('./area')

/**
 * 根据省市区名称查找对应的区域码
 * 用于在编辑地址时回显 van-area 选择器
 */
function findAreaCode(provinceName, cityName, districtName) {
  const { province_list, city_list, county_list } = areaList

  let provinceCode = ''
  for (const [code, name] of Object.entries(province_list)) {
    if (name === provinceName) {
      provinceCode = code
      break
    }
  }
  if (!provinceCode) return ''

  // 查找城市码 - 匹配同一省份下的所有城市（前2位相同）
  let cityCode = ''
  for (const [code, name] of Object.entries(city_list)) {
    if (name === cityName && code.substring(0, 2) === provinceCode.substring(0, 2)) {
      cityCode = code
      break
    }
  }
  if (!cityCode) return provinceCode

  // 查找区县码 - 匹配同一城市下的区县（前4位相同）
  if (districtName) {
    for (const [code, name] of Object.entries(county_list)) {
      if (name === districtName && code.substring(0, 4) === cityCode.substring(0, 4)) {
        return code
      }
    }
  }

  return cityCode
}

/**
 * 从地址字符串中尝试提取省市区信息
 * 用于地图选点后自动填充省市区
 */
function parseAddressRegion(addressStr) {
  if (!addressStr) return null

  const { province_list, city_list, county_list } = areaList

  let provinceName = ''
  let cityName = ''
  let districtName = ''

  // 尝试匹配省份
  for (const name of Object.values(province_list)) {
    if (addressStr.includes(name)) {
      provinceName = name
      break
    }
  }

  if (!provinceName) return null

  // 尝试匹配城市（同省份下）
  const provinceCode = Object.entries(province_list).find(([code, name]) => name === provinceName)[0]
  const provincePrefix = provinceCode.substring(0, 2)

  for (const [code, name] of Object.entries(city_list)) {
    if (code.substring(0, 2) === provincePrefix && addressStr.includes(name)) {
      cityName = name
      break
    }
  }

  // 尝试匹配区县（同城市下）
  if (cityName) {
    const cityEntry = Object.entries(city_list).find(([code, name]) => name === cityName && code.substring(0, 2) === provincePrefix)
    if (cityEntry) {
      const cityPrefix = cityEntry[0].substring(0, 4)
      for (const [code, name] of Object.entries(county_list)) {
        if (code.substring(0, 4) === cityPrefix && addressStr.includes(name)) {
          districtName = name
          break
        }
      }
    }
  }

  if (!provinceName) return null

  return {
    provinceName,
    cityName: cityName || '',
    districtName: districtName || ''
  }
}

module.exports = {
  findAreaCode,
  parseAddressRegion
}
