import axios from 'axios'
import type { ConversionHistory, UserProfile } from '@/types'

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const TOKEN_KEY = 'token'
const USER_KEY = 'user'

const api = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json'
  }
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  response => response,
  error => {
    const status = error.response?.status
    if ((status === 401 || status === 403) && !window.location.pathname.includes('/login')) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export interface ConversionRequest {
  file: File
  targetFormat: string
  outputFileName?: string
}

export interface ConversionResponse {
  id: number
  fileName: string
  fileUrl: string
  downloadUrl: string
  originalFormat: string
  targetFormat: string
  fileSize: number
  status: string
  createdAt: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  username: string
  role: string
  user: UserProfile
}

export interface RegisterRequest {
  username: string
  email: string
  password: string
  firstName: string
  lastName: string
}

const requireToken = () => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (!token) {
    throw new Error('Для выполнения операции нужно войти в аккаунт')
  }
  return token
}

const encodeApiPath = (path: string) => {
  const [pathname, query = ''] = path.split('?')
  const encodedPath = pathname
    .split('/')
    .map(segment => segment ? encodeURIComponent(decodeURIComponent(segment)) : segment)
    .join('/')
  return query ? `${encodedPath}?${query}` : encodedPath
}

export const conversionService = {
  async convertFile(request: ConversionRequest): Promise<ConversionResponse> {
    requireToken()

    const formData = new FormData()
    formData.append('file', request.file)
    formData.append('targetFormat', request.targetFormat)
    if (request.outputFileName) {
      formData.append('outputFileName', request.outputFileName)
    }

    const response = await api.post<ConversionResponse>('/conversion', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    return response.data
  },

  async downloadFile(fileNameOrUrl: string): Promise<Blob> {
    requireToken()

    const rawUrl = fileNameOrUrl.startsWith('/api/')
      ? fileNameOrUrl.substring('/api'.length)
      : `/files/${fileNameOrUrl}`
    const url = encodeApiPath(rawUrl)
    const response = await api.get(url, {
      responseType: 'blob'
    })
    return response.data
  },

  async getConversionHistory(): Promise<ConversionHistory[]> {
    requireToken()

    const response = await api.get<ConversionHistory[]>('/conversions/history')
    return response.data
  }
}

export const authService = {
  isAuthenticated(): boolean {
    return !!localStorage.getItem(TOKEN_KEY)
  },

  getStoredUser(): UserProfile | null {
    const rawUser = localStorage.getItem(USER_KEY)
    return rawUser ? JSON.parse(rawUser) as UserProfile : null
  },

  async login(request: LoginRequest): Promise<LoginResponse> {
    const response = await api.post<LoginResponse>('/auth/login', request)
    localStorage.setItem(TOKEN_KEY, response.data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(response.data.user))
    window.dispatchEvent(new Event('auth-changed'))
    return response.data
  },

  async register(request: RegisterRequest): Promise<LoginResponse> {
    const response = await api.post<LoginResponse>('/auth/register', request)
    localStorage.setItem(TOKEN_KEY, response.data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(response.data.user))
    window.dispatchEvent(new Event('auth-changed'))
    return response.data
  },

  async logout(): Promise<void> {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    window.dispatchEvent(new Event('auth-changed'))
  },

  async getProfile(): Promise<UserProfile> {
    const response = await api.get<UserProfile>('/auth/profile')
    localStorage.setItem(USER_KEY, JSON.stringify(response.data))
    window.dispatchEvent(new Event('auth-changed'))
    return response.data
  },

  async updateProfile(profile: Partial<UserProfile>): Promise<UserProfile> {
    const response = await api.put<UserProfile>('/auth/profile', profile)
    localStorage.setItem(USER_KEY, JSON.stringify(response.data))
    window.dispatchEvent(new Event('auth-changed'))
    return response.data
  }
}

export default api
