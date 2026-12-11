import request from '@/config/axios'

export interface AppSubmissionVO {
  id: number
  submissionNo: string
  moduleType: string
  bizTitle: string
  bizSummary?: string
  payload: Record<string, any>
  payloadVersion?: string
  status: number
  submitterId?: number
  submitterName?: string
  submitTime: string
  reviewerId?: number
  reviewerName?: string
  reviewTime?: string
  reviewComment?: string
  bizId?: number
}

export interface AppSubmissionPageReqVO extends PageParam {
  moduleType?: string
  status?: number
  bizTitle?: string
  submitterName?: string
}

export const getAppSubmissionPage = (params: AppSubmissionPageReqVO) =>
  request.get({ url: '/app/submission/page', params })

export const getAppSubmission = (id: number) =>
  request.get({ url: '/app/submission/get', params: { id } })

export const reviewAppSubmission = (data: { id: number; approved: boolean; comment?: string }) =>
  request.put({ url: '/app/submission/review', data })

export const replaceAppSubmissionAttachment = (data: { id: number; path: string; url: string }) =>
  request.put({ url: '/app/submission/attachment', data })

export interface SubmissionReviewCheck {
  canApprove: boolean
  conflictId?: number
  message?: string
  fields?: Array<{ label: string; submitted: string; existing: string; different: boolean }>
}
export const checkAppSubmissionReview = (id: number): Promise<SubmissionReviewCheck> =>
  request.get({ url: '/app/submission/review-check', params: { id } })
export const correctAppSubmissionIdentity = (data: {
  id: number; recordCode: string; surveyDate: string; noteTaker?: string; surveyLocation?: string;
  sampleLinenumber?: string; reason: string; payloadVersion: string
}) => request.put({ url: '/app/submission/identity', data })
