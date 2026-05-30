export interface ConversionHistory {
  id: number
  fileName: string
  originalFormat: string
  targetFormat: string
  fileSize: number
  status: 'COMPLETED' | 'FAILED' | 'IN_PROGRESS'
  createdAt: string
  fileUrl?: string
  downloadUrl: string
}

export interface UserProfile {
  id: number
  username: string
  email: string
  firstName: string
  lastName: string
  role: string
  totalConversions: number
  lastLogin: string
  createdAt: string
}

export interface AuthState {
  isAuthenticated: boolean
  user: UserProfile | null
  token: string | null
}
