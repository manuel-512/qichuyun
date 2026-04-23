import {
  CaretRight,
  Check,
  CircleCheck,
  CircleClose,
  CirclePlus,
  Close,
  Delete,
  DocumentAdd,
  DocumentCopy,
  Download,
  Edit,
  Key,
  Menu,
  Minus,
  Operation,
  Plus,
  Pointer,
  Refresh,
  RefreshLeft,
  RefreshRight,
  Search,
  Sort,
  Unlock,
  Upload,
  User,
  View
} from '@element-plus/icons-vue'

const components = [
  CaretRight,
  Check,
  CircleCheck,
  CircleClose,
  CirclePlus,
  Close,
  Delete,
  DocumentAdd,
  DocumentCopy,
  Download,
  Edit,
  Key,
  Menu,
  Minus,
  Operation,
  Plus,
  Pointer,
  Refresh,
  RefreshLeft,
  RefreshRight,
  Search,
  Sort,
  Unlock,
  Upload,
  User,
  View
]

export default {
  install: (app) => {
    components.forEach((component) => {
      app.component(component.name, component)
    })
  }
}
