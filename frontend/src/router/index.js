import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../components/Layout/Layout.vue'
import Repositories from '../views/Repositories.vue'
import RepositoryDetail from '../views/RepositoryDetail-Enhanced.vue'
import Exam from '../views/Exam.vue'
import Review from '../views/Review.vue'
import Statistics from '../views/Statistics.vue'
import Group from '../views/Group.vue'
import GroupDetail from '../views/GroupDetail.vue'
import Profile from '../views/Profile.vue'
import Community from '../views/Community.vue'
import Focusmode from '../views/Focusmode.vue'
import StudyRoomList from '../views/StudyRoomList.vue'
import StudyRoom from '../views/StudyRoom.vue'

const routes = [
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: '',
        redirect: '/repositories'
      },
      {
        path: 'repositories',
        name: 'Repositories',
        component: Repositories
      },
      {
        path: 'repositories/:id',
        name: 'RepositoryDetail',
        component: RepositoryDetail,
        props: true
      },
      {
        path: 'exam',
        name: 'Exam',
        component: Exam
      },
      {
        path: 'review',
        name: 'Review',
        component: Review
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: Statistics
      },
      {
        path: 'group',
        name: 'Group',
        component: Group
      },
      {
        path: 'group/:id',
        name: 'GroupDetail',
        component: GroupDetail,
        props: true
      },
      {
        path: 'profile',
        name: 'Profile',
        component: Profile
      },
      {
        path: 'community',
        name: 'Community',
        component: Community
      },
      {
        path: 'focus-mode',
        name: 'FocusMode',
        component: Focusmode
      },
      {
        path: 'study-rooms',
        name: 'study-rooms',
        component: StudyRoomList
      },
      {
        path: 'study-rooms/:id',
        name: 'study-room',
        component: StudyRoom
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router