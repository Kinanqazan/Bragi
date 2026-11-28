import React, { useMemo } from 'react'
import {
  CreateButton,
  Datagrid,
  EditButton,
  NumberField,
  TextField,
  BulkDeleteButton,
  useTranslate,
} from 'react-admin'
import { makeStyles } from '@material-ui/core/styles'
import { useMediaQuery } from '@material-ui/core'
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
  playlistList: {
    [theme.breakpoints.up('md')]: {
      '& .MuiPaper-root': {
        backgroundColor: 'transparent',
        boxShadow: 'none',
      },
    },
  },
  grid: {
    [theme.breakpoints.up('md')]: {
      '& .MuiTableCell-root': {
        borderBottom: 0,
      },
      '& .MuiTableHead-root .MuiTableCell-root': {
        backgroundColor: 'transparent',
        borderBottom: `1px solid ${theme.palette.divider}`,
        color: theme.palette.text.secondary,
        fontSize: '0.75rem',
        fontWeight: 700,
        textTransform: 'uppercase',
      },
      '& .MuiTableRow-root': {
        backgroundColor: 'transparent',
      },
      '& .MuiTableBody-root .MuiTableRow-root:hover': {
        backgroundColor: theme.palette.action.hover,
      },
    },
  },
}))

const PlaylistFilter = (props) => {
  const translate = useTranslate()
  const isNotSmall = useMediaQuery((theme) => theme.breakpoints.up('sm'))

  return (
    <ModernFilterBar resource="playlist" searchSource="q" {...props}>
      <CreateButton basePath="/playlist">
        {translate('ra.action.create')}
      </CreateButton>
      {isNotSmall && <ToggleFieldsMenu resource="playlist" />}
    </ModernFilterBar>
  )
}

const PlaylistListBulkActions = (props) => {
  const classes = useStyles()
  return (
    <>
      <BulkDeleteButton {...props} className={classes.button} />
    </>
  )
}

const PlaylistList = (props) => {
  const classes = useStyles()
  const isXsmall = useMediaQuery((theme) => theme.breakpoints.down('xs'))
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
      bulkActionButtons={!isXsmall && <PlaylistListBulkActions />}
    >
      <Datagrid className={classes.grid} rowClick="show" isRowSelectable={(r) => isWritable(r?.ownerId)}>
        <ArtworkAvatar source="id" variant="square" />
        <TextField source="name" />
        {columns}
        <Writable>
          <EditButton />
        </Writable>
      </Datagrid>
    </List>
  )
}

export default PlaylistList
