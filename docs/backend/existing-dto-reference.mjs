// Melengkapi DTO dan endpoint lama yang bertambah field pada V22-V44.
// Dipanggil paling akhir agar salinan DTO di dalam contoh lain ikut dilengkapi.
import {allowNull, id} from './reference-helpers.mjs';

const at = '2026-12-28T07:00:00Z';
const reason = 'Isi dan kunci sudah diperiksa';

export function refreshExistingReference({schemas, examples: e, existing}) {
  setNestedExamples(e);
  allowNullFields(schemas);
  const added = addedFields(e);
  for (const [name, value] of Object.entries(e)) fill(value, schemas[name], name, schemas, added);
  for (const endpoint of existing) {
    if (!endpoint.example || !endpoint.response) continue;
    for (const item of endpoint.array ? endpoint.example : [endpoint.example]) fill(item, schemas[endpoint.response], endpoint.response, schemas, added);
  }
  updateNotes(existing);
}

function setNestedExamples(e) {
  Object.assign(e, {
    IntegrityPolicy: {violationCount: 0, maximumViolations: 3},
    ScheduledRenewal: {startsAt: '2026-12-01T00:00:00Z', endsAt: '2027-01-01T00:00:00Z', plan: e.MembershipPlan},
    DailyGoal: {targetQuestions: 30, answeredQuestions: 12, completed: false},
    DailyStudyGoal: {date: '2026-12-28', targetMinutes: 20, completedSeconds: 900, completedMinutes: 15, percentage: 75, completed: false, rewardEligible: false},
    WeeklyDay: {date: '2026-12-28', day: 'MONDAY', completedSessions: 1, studySeconds: 900, active: true},
    PointsSummary: {balance: 125, updatedAt: at},
    Recommendation: {resourceType: 'ATTEMPT', resourceId: id(6), title: 'Tryout UTBK Contoh', reasonCode: 'RESUME_ATTEMPT', reasonLabel: 'Lanjutkan sesi yang belum selesai'},
    PolicyUsage: {blueprintVersions: 1, assessmentVersions: 0, scoreRuns: 0, leaderboardCohorts: 0, total: 1},
    SourceMetadata: {id: id(100), code: 'UTBK_2025_A', title: 'Sumber UTBK 2025 paket A', sourceYear: 2025, status: 'ACTIVE', usageScope: 'BOTH'},
    RankingScope: {type: 'GLOBAL', targetKind: null, targetInstitution: null, targetProgram: null, label: 'Peringkat Global'},
    RankingStatistics: {averageScore: 80, highestScore: 80, lowestScore: 80, completedAttempts: 2, rankedParticipants: 1},
    RankingPolicy: {version: 'CURRENT_RANK_V1', attemptPolicy: 'BEST', scorePolicy: 'COHORT_SCORE', tieBreakers: ['TOTAL_SCORE_DESC'], integrityReviewRequired: false},
    PublishOptions: {expectedVersionId: id(8), expectedRevision: 0, reason}
  });
  const weekdays = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  const dates = ['2026-12-28', '2026-12-29', '2026-12-30', '2026-12-31', '2027-01-01', '2027-01-02', '2027-01-03'];
  const days = weekdays.map((day, index) => index === 0 ? e.WeeklyDay : {date: dates[index], day, completedSessions: 0, studySeconds: 0, active: false});
  e.WeeklyGoal = {targetSessions: 7, completedSessions: 1, periodStart: dates[0], periodEnd: dates[6], percentage: 14, completed: false, rewardEligible: false, days};
}

function addedFields(e) {
  const packageMetadata = {packageNumber: 1, editionYear: 2027, description: 'Paket latihan UTBK edisi 2027'};
  return {
    SessionResponse: {integrity: e.IntegrityPolicy},
    AnswerResponse: {response: null},
    AttemptQuestionResponse: {response: null, images: [], passage: null},
    AssessmentStatus: {availability: e.AssessmentAvailability, available: [e.AvailableAssessment]},
    Membership: {accessEndsAt: '2026-12-01T00:00:00Z', scheduledRenewals: []},
    StudentDashboard: {dailyGoal: e.DailyGoal, weeklyGoal: e.WeeklyGoal, dailyStudyGoal: e.DailyStudyGoal, points: e.PointsSummary, recommendation: e.Recommendation},
    Cohort: {cohortType: 'WEEKLY_PERFORMANCE', code: 'UTBK_2026_11', eventStatus: 'OPEN', registrationStart: null, registrationEnd: null,
      attemptStart: null, attemptEnd: null, publicationAt: null},
    RankingEntry: {previousRank: 2, rankDelta: 1, previousTotalScore: 75, scoreDelta: 5, comparisonAt: '2026-11-20T17:00:00Z', rankMovement: 'UP', completedAttempts: 2},
    Rankings: {scope: e.RankingScope, statistics: e.RankingStatistics, rankingPolicy: e.RankingPolicy, calculatedAt: '2026-11-21T07:00:00Z', publishedAt: null},
    TryoutCard: packageMetadata,
    BlueprintResponse: {...packageMetadata, revision: 0},
    BlueprintSection: {sources: [e.SourceMetadata]},
    PolicyResponse: {deletable: false, usage: e.PolicyUsage},
    BlueprintVersion: {scoringPolicy: {...e.PolicyResponse, deletable: false, usage: e.PolicyUsage}},
    TopicRequest: {code: 'ARITMETIKA'},
    BlueprintStatusRequest: {expectedRevision: 0},
    QuestionSource: {revision: 0, publishedToStudents: false, practiceQuestionCount: 40},
    QuestionContent: {answerPayload: null, passage: null},
    SectionRequest: {topicId: null, sourceYear: null},
    TemplateVersion: {schemaVersion: 1},
    WorkbookImport: {originalName: 'soal-utbk.xlsx', uploader: e.UploadUploader},
    UploadHistoryItem: {invalidUnsavedCount: 44, validUnsavedCount: 104, draftCount: 2, publishedCount: 10, poolEligibleCount: 10, snapshotToken: 'example-snapshot-token'}
  };
}

function allowNullFields(schemas) {
  allowNull(schemas, {
    SessionResponse: ['integrity'],
    Membership: ['accessEndsAt'],
    PointsSummary: ['updatedAt'],
    StudentDashboard: ['recommendation'],
    Cohort: ['registrationStart', 'registrationEnd', 'attemptStart', 'attemptEnd', 'publicationAt'],
    RankingEntry: ['previousRank', 'rankDelta', 'previousTotalScore', 'scoreDelta', 'comparisonAt'],
    RankingScope: ['targetKind', 'targetInstitution', 'targetProgram'],
    RankingStatistics: ['averageScore', 'highestScore', 'lowestScore'],
    Rankings: ['calculatedAt', 'publishedAt'],
    TryoutCard: ['packageNumber', 'editionYear', 'description'],
    BlueprintResponse: ['packageNumber', 'editionYear', 'description'],
    SourceMetadata: ['sourceYear'],
    SourceStatus: ['expectedRevision']
  });
}

// Menelusuri contoh mengikuti skema dan mengisi hanya field yang belum ada.
function fill(value, schema, name, schemas, added) {
  if (!schema || value === null || typeof value !== 'object') return;
  if (schema.$ref) {
    const target = schema.$ref.split('/').at(-1);
    return fill(value, schemas[target], target, schemas, added);
  }
  if (schema.anyOf) return fill(value, schema.anyOf.find(option => option.type !== 'null'), name, schemas, added);
  if (Array.isArray(value)) return value.forEach(item => fill(item, schema.items, null, schemas, added));
  for (const [field, content] of Object.entries(added[name] ?? {})) {
    if (!Object.hasOwn(value, field)) value[field] = structuredClone(content);
  }
  for (const [field, property] of Object.entries(schema.properties ?? {})) fill(value[field], property, null, schemas, added);
}

function updateNotes(existing) {
  const find = (method, path) => {
    const endpoint = existing.find(item => item.method === method && item.path === '/api/v1' + path);
    if (!endpoint) throw Error('Missing endpoint ' + method + ' ' + path);
    return endpoint;
  };
  const extend = (endpoint, {errors = [], notes = []}) => {
    endpoint.errors = [...(endpoint.errors ?? []), ...errors];
    endpoint.notes = [...(endpoint.notes ?? []), ...notes];
  };

  const publish = find('post', '/staff/questions/{id}/publish');
  publish.request = 'PublishOptions';
  extend(publish, {errors: ['400 PUBLICATION_TOKEN_REQUIRED', '409 REVISION_CONFLICT'],
    notes: ['Body opsional. Jika dikirim, expectedVersionId, expectedRevision, dan reason harus lengkap.']});
  const embargoed = '409 RESULT_EMBARGOED untuk sesi EVENT dan WEEKLY_CHALLENGE sebelum admin mengumumkan peringkat';
  extend(find('get', '/users/current/attempts/{id}/result'), {errors: [embargoed]});
  extend(find('get', '/users/current/attempts/{id}/review'), {errors: [embargoed]});
  extend(find('get', '/users/current/attempts/{attemptId}/questions/{position}'),
    {notes: ['Kunci dan pembahasan sesi EVENT atau WEEKLY_CHALLENGE tetap null sampai peringkat diumumkan.']});
  const hiddenScore = 'Skor sesi EVENT dan WEEKLY_CHALLENGE bernilai null sampai peringkat diumumkan, walaupun status sesi sudah COMPLETED.';
  extend(find('get', '/users/current/attempts'), {notes: [hiddenScore]});
  extend(find('get', '/users/current/learning-history'), {notes: [hiddenScore]});
  const skippedScore = 'Skor sesi EVENT dan WEEKLY_CHALLENGE belum dihitung di sini sampai peringkat diumumkan.';
  for (const path of ['/users/current/dashboard', '/tryouts', '/catalog/tryouts']) extend(find('get', path), {notes: [skippedScore]});
  extend(find('get', '/leaderboards/cohorts/{id}/entries'), {errors: ['409 LEADERBOARD_NOT_PUBLISHED untuk EVENT dan WEEKLY_CHALLENGE yang belum diumumkan'],
    notes: ['rankMovement: NEW, UP, DOWN, atau SAME, dihitung dari snapshot pembanding.',
      'WEEKLY_PERFORMANCE tidak memakai tahap publish, jadi peringkatnya selalu bisa dibaca.',
      'rankingPolicy.scorePolicy: FIXED_EVENT_FORM untuk EVENT, BALANCED_VARIANT_FORMS untuk WEEKLY_CHALLENGE, dan COHORT_SCORE untuk WEEKLY_PERFORMANCE.']});
}
