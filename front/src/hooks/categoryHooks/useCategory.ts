import { ref } from 'vue'

export function useCategory() {
    const activeType = ref<'dish' | 'setmeal'>('dish')

    // 模拟数据，实际项目中应该根据 activeType 请求不同的接口
    const categoryList = ref([
        { id: 1, name: '热销菜品', sort: 1, status: 1, type: 'dish' },
        { id: 2, name: '经典川菜', sort: 2, status: 1, type: 'dish' },
        { id: 3, name: '养生汤品', sort: 3, status: 0, type: 'dish' },
        { id: 4, name: '商务套餐', sort: 1, status: 1, type: 'setmeal' },
        { id: 5, name: '家庭套餐', sort: 2, status: 1, type: 'setmeal' },
        { id: 6, name: '儿童套餐', sort: 3, status: 1, type: 'setmeal' }
    ])

    const handleAdd = () => {
        console.log('新增分类', activeType.value)
    }

    const handleEdit = (item: any) => {
        console.log('编辑分类', item)
    }

    return {
        activeType,
        categoryList,
        handleAdd,
        handleEdit
    }
}