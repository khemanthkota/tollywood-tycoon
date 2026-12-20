sub init()
    m.board = CreateObject("roSGNode", "Group")
    m.board.visible = false
    m.top.appendChild(m.board)
    m.menu = m.top.findNode("menu")
    m.status = m.top.findNode("status")
    m.host = ""
    m.code = ""
    m.modes = ["bid", "code", "trivia"]
    m.modeIndex = 0
    m.menu.buttons = ["Host IP address","Room code","Change game","Connect","Find organizer on Wi-Fi"]
    m.menu.observeField("buttonSelected", "choose")
    m.menu.setFocus(true)
    refresh()
end sub

sub refresh()
    m.status.text = "Host: " + m.host + "   Room: " + m.code + "   Game: " + m.modes[m.modeIndex]
end sub

sub choose()
    choice = m.menu.buttonSelected
    if choice = 0 or choice = 1
        m.edit = choice
        d = CreateObject("roSGNode", "KeyboardDialog")
        d.title = "Enter host IPv4 address"
        d.text = m.host
        if choice = 1
            d.title = "Enter six-digit room code"
            d.text = m.code
        end if
        d.buttons = ["Save", "Cancel"]
        d.observeField("buttonSelected", "saveEntry")
        m.top.dialog = d
    else if choice = 2
        m.modeIndex = (m.modeIndex + 1) mod 3
        refresh()
    else if choice = 4
        if m.scan <> invalid then m.scan.control = "STOP"
        m.scan = CreateObject("roSGNode", "OrganizerScan")
        m.scan.observeField("hosts", "organizersFound")
        m.status.text = "Searching Wi-Fi..."
        m.scan.control = "RUN"
    else if choice = 3
        ip = CreateObject("roRegex", "^([0-9]{1,3}\.){3}[0-9]{1,3}$", "")
        code = CreateObject("roRegex", "^[0-9]{6}$", "")
        valid = ip.isMatch(m.host) and code.isMatch(m.code)
        if valid
            for each part in m.host.split(".")
                if val(part) > 255 then valid = false
            end for
        end if
        if valid
            startRoom()
        else
            m.status.text = "Enter a valid IPv4 address and six-digit room code."
        end if
    end if
end sub

sub saveEntry()
    d = m.top.dialog
    if d = invalid then return
    if d.buttonSelected = 0
        if m.edit = 0
            m.host = d.text.trim()
        else
            m.code = d.text.trim()
        end if
    end if
    d.close = true
    refresh()
end sub

sub startRoom()
    if m.poll <> invalid then m.poll.control = "STOP"
    m.poll = CreateObject("roSGNode", "RoomPoll")
    m.poll.url = "http://" + m.host + ":8080/tv-state.json?mode=" + m.modes[m.modeIndex] + "&code=" + m.code
    m.poll.observeField("snapshot", "renderSnapshot")
    m.status.text = "Connecting..."
    m.poll.control = "RUN"
end sub

sub renderSnapshot()
    s = m.poll.snapshot
    if s = invalid then return
    if s.type = "error"
        m.status.text = s.message
        m.status.visible = true
        m.status.translation = [80, 650]
        return
    end if
    title = m.top.findNode("gameTitle")
    body = m.top.findNode("gameBody")
    m.menu.visible = false
    m.status.visible = false
    m.status.translation = [80, 520]
    m.board.visible = false
    title.visible = true
    body.visible = true
    lines = []
    if s.type = "state"
        a = s.state
        title.text = "AUCTION | " + a.phase
        if a.lot <> invalid then lines.push(a.lot.name)
        if a.high <> invalid then lines.push(a.high.name + " : " + a.high.amount.toStr() + " CC")
        if a.remaining <> invalid then lines.push(a.remaining.toStr() + " seconds")
        for each p in a.players
            lines.push(p.name + " : " + p.budget.toStr() + " CC")
        end for
    else if s.type = "code_state"
        title.text = "CODEWORDS | " + s.turn
        if s.winner <> invalid and s.winner <> "" then title.text = s.winner + " wins!"
        if s.clue <> invalid then lines.push(s.clue)
        row = ""
        i = 0
        for each card in s.cards
            label = card.name
            if card.open and card.color <> invalid then label = label + " (" + card.color + ")"
            row = row + label + "   "
            i = i + 1
            if i mod 5 = 0
                lines.push(row)
                row = ""
            end if
        end for
    else if s.type = "trivia_state"
        title.text = "TRIVIA"
        if s.question <> invalid then lines.push(s.question)
        i = 0
        for each option in s.options
            prefix = ""
            if s.revealed and s.correct = i then prefix = "CORRECT: "
            lines.push(prefix + option)
            i = i + 1
        end for
        for each p in s.players
            lines.push(p.name + " : " + p.score.toStr())
        end for
    end if
    body.text = lines.join(chr(10))
    body.visible = false
    if s.type = "code_state"
        drawBoard(s)
    else if s.type = "state"
        drawAuction(s.state)
    else if s.type = "trivia_state"
        drawTrivia(s)
    else
        body.visible = true
    end if
end sub

function onKeyEvent(key as String, press as Boolean) as Boolean
    if press and key = "back" and m.poll <> invalid
        m.poll.control = "STOP"
        m.poll = invalid
        m.top.findNode("gameTitle").visible = false
        m.top.findNode("gameBody").visible = false
        m.board.visible = false
        m.status.translation = [80, 520]
        m.menu.visible = true
        m.status.visible = true
        m.menu.setFocus(true)
        refresh()
        return true
    end if
    return false
end function

sub drawBoard(s as Object)
    m.board.removeChildrenIndex(m.board.getChildCount(), 0)
    clue = CreateObject("roSGNode", "Label")
    clue.translation = [60, 220]
    clue.width = 1160
    clue.height = 40
    clue.horizAlign = "center"
    if s.clue <> invalid then clue.text = s.clue
    m.board.appendChild(clue)
    i = 0
    for each card in s.cards
        tile = CreateObject("roSGNode", "Rectangle")
        tile.translation = [60 + (i mod 5) * 234, 270 + int(i / 5) * 76]
        tile.width = 222
        tile.height = 66
        tile.color = "0xE7D3AEFF"
        ink = "0x211A24FF"
        if card.open
            if card.color = "red" then tile.color = "0xA92E42FF"
            if card.color = "blue" then tile.color = "0x295B9CFF"
            if card.color = "neutral" then tile.color = "0x72685EFF"
            if card.color = "assassin" then tile.color = "0x101018FF"
            ink = "0xFFFFFFFF"
        end if
        label = CreateObject("roSGNode", "Label")
        label.width = 222
        label.height = 66
        label.horizAlign = "center"
        label.vertAlign = "center"
        label.wrap = true
        label.color = ink
        label.text = card.name
        tile.appendChild(label)
        m.board.appendChild(tile)
        i = i + 1
    end for
    m.board.visible = true
end sub

sub panel(x as Integer, y as Integer, w as Integer, h as Integer, value as String, bg as String, ink as String)
    tile = CreateObject("roSGNode", "Rectangle")
    tile.translation = [x,y]
    tile.width = w
    tile.height = h
    tile.color = bg
    label = CreateObject("roSGNode", "Label")
    label.width = w
    label.height = h
    label.horizAlign = "center"
    label.vertAlign = "center"
    label.wrap = true
    label.color = ink
    label.text = value
    tile.appendChild(label)
    m.board.appendChild(tile)
end sub

sub drawAuction(a as Object)
    m.board.removeChildrenIndex(m.board.getChildCount(), 0)
    name = "Waiting for organizer"
    if a.lot <> invalid then name = a.lot.name
    panel(60,240,1160,100,name,"0x392A45FF","0xFFD18AFF")
    bid = "Awaiting first bid"
    if a.high <> invalid then bid = a.high.name + "  |  " + a.high.amount.toStr() + " CC"
    panel(60,350,760,100,bid,"0x503A38FF","0xFFD18AFF")
    clock = "Manual auction"
    if a.remaining <> invalid then clock = a.remaining.toStr() + " seconds"
    panel(840,350,380,100,clock,"0x34263EFF","0xFFFFFFFF")
    i = 0
    for each p in a.players
        if i < 20
            panel(60+(i mod 5)*234,465+int(i/5)*48,222,42,p.name+" | "+p.budget.toStr()+" CC","0x352537FF","0xFFFFFFFF")
        end if
        i = i + 1
    end for
    m.board.visible = true
end sub

sub drawTrivia(s as Object)
    m.board.removeChildrenIndex(m.board.getChildCount(), 0)
    question = "Waiting for organizer"
    if s.question <> invalid and s.question <> "" then question = s.question
    if s.finished then question = "Final results"
    panel(60,235,1160,110,question,"0x392A45FF","0xFFD18AFF")
    i = 0
    for each option in s.options
        bg = "0x352537FF"
        if s.revealed and s.correct = i then bg = "0x245B3EFF"
        if i < 4 then panel(60+(i mod 2)*590,355+int(i/2)*85,570,75,chr(65+i)+". "+option,bg,"0xFFFFFFFF")
        i = i + 1
    end for
    scores = []
    for each p in s.players
        scores.push(p.name+" : "+p.score.toStr())
    end for
    panel(60,535,1160,120,scores.join("   |   "),"0x252039FF","0xFFD18AFF")
    m.board.visible = true
end sub

sub organizersFound()
    hosts = m.scan.hosts
    if hosts.count() = 0
        m.status.text = "No organizer found. Enter host IP manually."
        return
    end if
    m.foundHosts = hosts
    d = CreateObject("roSGNode", "Dialog")
    d.title = "Select organizer"
    d.buttons = hosts
    d.observeField("buttonSelected", "selectOrganizer")
    m.top.dialog = d
end sub
sub selectOrganizer()
    d = m.top.dialog
    if d = invalid then return
    i = d.buttonSelected
    if i >= 0 and i < m.foundHosts.count() then m.host = m.foundHosts[i]
    d.close = true
    refresh()
end sub
