import { request } from '@/utils/request';

export type SubmissionModuleType =
  | 'PLANT_SITE'
  | 'PLANT_QUADRAT'
  | 'PLANT_MONITOR'
  | 'ANIMAL_BIRD'
  | 'ANIMAL_MAMMAL'
  | 'ANIMAL_FISH'
  | 'ANIMAL_AMPHIBIAN'
  | 'ANIMAL_REPTILE'
  | 'ANIMAL_NEST'
  | 'ANIMAL_NEST_RECORD'
  | 'ANIMAL_EPIDEMIC_RECORD'
  | 'ENV_METEOROLOGY'
  | 'ENV_HYDROLOGY'
  | 'ENV_WATER_QUALITY'
  | 'ENV_STATION';

export interface MySubmission {
  id: number;
  submissionNo: string;
  moduleType: SubmissionModuleType;
  bizTitle: string;
  bizSummary?: string;
  status: number;
  submitTime: string | number;
  reviewTime?: string | number;
  reviewComment?: string;
  bizId?: number;
}

export const appSubmissionApi = {
  create: (data: {
    moduleType: SubmissionModuleType;
    bizTitle: string;
    bizSummary?: string;
    clientRecordId?: string;
    payload: Record<string, any>;
  }) => request.post<number>('/app/submission/create', data, { silent: true }),
  getMyPage: (params: any, silent = false) => request.get<{ list: MySubmission[]; total: number }>('/app/submission/my-page', params, { silent })
};
