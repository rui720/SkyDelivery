import request from '@/utils/request'

export const uploadFile = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  
  return request({
    url: '/api/common/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
