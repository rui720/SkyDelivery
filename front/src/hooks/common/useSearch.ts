import { reactive, watch } from 'vue'

export interface SearchConfig {
  watchFields?: string[]
  debounceTime?: number
}

export function useSearch(
    initialForm: Record<string, any>,
    onSearch: () => void,
    config: SearchConfig = {}
) {
  const searchForm = reactive({ ...initialForm })
  const { watchFields = [], debounceTime = 300 } = config

  const handleSearch = () => {
    onSearch()
  }

  const handleReset = () => {
    Object.keys(initialForm).forEach(key => {
      searchForm[key] = initialForm[key]
    })
    onSearch()
  }

  let searchTimer: ReturnType<typeof setTimeout> | null = null

  watchFields.forEach(field => {
    watch(
        () => searchForm[field],
        () => {
          if (searchTimer) {
            clearTimeout(searchTimer)
          }
          searchTimer = setTimeout(() => {
            onSearch()
          }, debounceTime)
        }
    )
  })

  return {
    searchForm,
    handleSearch,
    handleReset
  }
}
