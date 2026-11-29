import React, { useMemo, useRef, useEffect } from 'react'
import {
  CreateButton,
  Datagrid,
  EditButton,
  NumberField,
  TextField,
  BulkDeleteButton,
  useTranslate,
  useListContext,
  useDataProvider,
  useNotify,
} from 'react-admin'
import { makeStyles } from '@material-ui/core/styles'
import { IconButton, useMediaQuery } from '@material-ui/core'
import PlayArrowIcon from '@material-ui/icons/PlayArrow'
import CloseIcon from '@material-ui/icons/Close'
import { useDispatch } from 'react-redux'
import { playTracks } from '../actions'
import recordsToMap from '../common/recordsToMap'
import {
  ArtworkAvatar,
  DurationField,
  List,
  ModernFilterBar,
  ToggleFieldsMenu,
  Writable,
  isWritable,
  useSelectedFields,
  useResourceRefresh,
} from '../common'
import { songFilterStyles } from '../song/SongList'

const useStyles = makeStyles((theme) => ({
  ...songFilterStyles(theme),
  button: {
    color: theme.palette.type === 'dark' ? 'white' : undefined,
  },
  bulkActionsDisplayed: {
    [theme.breakpoints.up('md')]: { marginTop: '0 !important' },
  },
  playlistList: {
    [theme.breakpoints.up('md')]: {
      height: '100%',
      overflowY: 'auto',
      '& .MuiPaper-root': {
        backgroundColor: 'transparent !important',
        backgroundImage: 'none !important',
        boxShadow: 'none !important',
      },
    },
  },
  grid: {
    [theme.breakpoints.up('md')]: {
      '& .MuiTableCell-root': {
        borderBottom: 0,
      },
      '& .column-id': { width: 72 },
      '& .column-name': { width: '45%' },
      '& .MuiTableHead-root .MuiTableCell-root': {
        backgroundColor: 'transparent !important',
        borderBottom: `1px solid ${theme.palette.divider}`,
        color: theme.palette.text.secondary,
        fontSize: '0.75rem',
        fontWeight: 700,
        textTransform: 'uppercase',
      },
      '& .MuiTableRow-root': {
        backgroundColor: 'transparent !important',
      },
      '& .MuiTableBody-root .MuiTableRow-root:hover': {
        backgroundColor: `${theme.palette.action.hover} !important`,
      },
      '& .MuiTableBody-root .MuiTableRow-root.Mui-selected': {
        backgroundColor: `${theme.palette.action.selected} !important`,
      },
    },
  },
}))

const PlaylistFilter = (props) => {
  const translate = useTranslate()
  const { selectedIds = [], onUnselectItems } = useListContext()
  const isNotSmall = useMediaQuery((theme) => theme.breakpoints.up('sm'))

  return (
    <ModernFilterBar resource="playlist" searchSource="q" {...props}>
      {selectedIds.length > 0 && (
        <>
          <span>{selectedIds.length} selected</span>
          <IconButton
            size="small"
            aria-label="Clear selection"
            onClick={onUnselectItems}
          >
            <CloseIcon />
          </IconButton>
          <BulkDeleteButton
            resource="playlist"
            selectedIds={selectedIds}
            onUnselectItems={onUnselectItems}
          />
        </>
      )}
      <CreateButton basePath="/playlist">
        {translate('ra.action.create')}
      </CreateButton>
      {isNotSmall && <ToggleFieldsMenu resource="playlist" />}
    </ModernFilterBar>
  )
}

const PlaylistPlay = ({ record }) => {
  const dispatch = useDispatch()
  const dataProvider = useDataProvider()
  const notify = useNotify()
  return (
    <IconButton
      size="small"
      aria-label={`Play ${record?.name || 'playlist'}`}
      onClick={(event) => {
        event.stopPropagation()
        dataProvider
          .getList('playlistTrack', {
            pagination: { page: 1, perPage: 0 },
            sort: { field: 'id', order: 'ASC' },
            filter: { playlist_id: record.id },
          })
          .then(({ data }) => dispatch(playTracks(recordsToMap(data))))
          .catch(() => notify('ra.page.error', 'warning'))
      }}
    >
      <PlayArrowIcon />
    </IconButton>
  )
}

const PlaylistGrid = ({ children, ...props }) => {
  const isDesktop = useMediaQuery((theme) => theme.breakpoints.up('md'))
  const {
    ids = [],
    data = {},
    selectedIds = [],
    onToggleItem,
  } = useListContext()
  const timer = useRef(null)
  const longPressed = useRef(false)
  const start = useRef(null)
  useEffect(() => () => clearTimeout(timer.current), [])
  const rowId = (target) => {
    const row = target.closest('tbody tr')
    if (!row) return undefined
    return ids[Array.from(row.parentElement.children).indexOf(row)]
  }
  return (
    <div
      onPointerDownCapture={(event) => {
        if (
          !isDesktop ||
          event.button !== 0 ||
          event.target.closest('button, a, input')
        )
          return
        const id = rowId(event.target)
        if (id == null || !isWritable(data[id]?.ownerId)) return
        longPressed.current = false
        start.current = { x: event.clientX, y: event.clientY }
        clearTimeout(timer.current)
        timer.current = setTimeout(() => {
          longPressed.current = true
          onToggleItem(id)
        }, 500)
      }}
      onPointerMoveCapture={(event) => {
        if (
          start.current &&
          Math.hypot(
            event.clientX - start.current.x,
            event.clientY - start.current.y,
          ) > 10
        )
          clearTimeout(timer.current)
      }}
      onPointerUpCapture={() => clearTimeout(timer.current)}
      onPointerCancelCapture={() => clearTimeout(timer.current)}
      onClickCapture={(event) => {
        if (!isDesktop || event.target.closest('button, a, input')) return
        const id = rowId(event.target)
        if (longPressed.current) {
          longPressed.current = false
          event.stopPropagation()
          event.preventDefault()
        } else if (
          selectedIds.length &&
          id != null &&
          isWritable(data[id]?.ownerId)
        ) {
          event.stopPropagation()
          event.preventDefault()
          onToggleItem(id)
        }
      }}
    >
      <Datagrid {...props}>{children}</Datagrid>
    </div>
  )
}

const PlaylistList = (props) => {
  const classes = useStyles()
  const isXsmall = useMediaQuery((theme) => theme.breakpoints.down('xs'))
  const isDesktop = useMediaQuery((theme) => theme.breakpoints.up('md'))
  useResourceRefresh('playlist')

  const toggleableFields = useMemo(
    () => ({
      songCount: !isXsmall && <NumberField source="songCount" />,
      duration: <DurationField source="duration" />,
      comment: <TextField source="comment" />,
    }),
    [isXsmall],
  )

  const columns = useSelectedFields({
    resource: 'playlist',
    columns: toggleableFields,
    defaultOff: ['comment'],
  })

  return (
    <List
      {...props}
      exporter={false}
      sort={{ field: 'name', order: 'ASC' }}
      filters={<PlaylistFilter />}
      actions={false}
      className={classes.playlistList}
      classes={{ bulkActionsDisplayed: classes.bulkActionsDisplayed }}
      bulkActionButtons={
        isDesktop ? false : !isXsmall && <BulkDeleteButton className={classes.button} />
      }
    >
      <PlaylistGrid
        className={classes.grid}
        rowClick="show"
        isRowSelectable={(r) => isWritable(r?.ownerId)}
      >
        <PlaylistPlay sortable={false} />
        <ArtworkAvatar source="id" variant="square" />
        <TextField source="name" />
        {columns}
        <Writable>
          <EditButton />
        </Writable>
      </PlaylistGrid>
    </List>
  )
}

export default PlaylistList
