import { useQuery } from '@tanstack/react-query'
import { fetchMe } from './api'

export const useMe = () => useQuery({ queryKey: ['me'], queryFn: fetchMe, staleTime: 5 * 60_000 })
